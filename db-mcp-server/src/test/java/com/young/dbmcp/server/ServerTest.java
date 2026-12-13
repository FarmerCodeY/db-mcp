package com.young.dbmcp.server;

import com.young.dbmcp.server.config.LocalAccessConfig;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.HttpClientStreamableHttpTransport;
import io.modelcontextprotocol.spec.McpSchema.CallToolRequest;
import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.mock.env.MockEnvironment;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class ServerTest {
    private static final String TOKEN = UUID.randomUUID().toString();
    private static final String ID = UUID.randomUUID().toString();
    @LocalServerPort int port;

    @DynamicPropertySource
    static void properties(DynamicPropertyRegistry props) {
        props.add("DB_MCP_TOKEN", () -> TOKEN);
        String prefix = "standalone.assets." + ID + ".";
        Map.of("name","fixture","environment","TEST","engine","MYSQL","host","127.0.0.1",
                "port","3306","username","mcp_check","password-env","DB_MCP_PASSWORD_" + ID.replace("-", "").toUpperCase())
                .forEach((k,v) -> props.add(prefix + k, () -> v));
    }

    @Test void rejectsMissingStartupToken() {
        assertThrows(IllegalStateException.class, () -> new LocalAccessConfig().bearerFilter(new MockEnvironment()));
    }

    @Test void rejectsBadCredentialsAndOrigin() throws Exception {
        var http = HttpClient.newHttpClient();
        var req = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp"))
                .timeout(Duration.ofSeconds(5)).POST(HttpRequest.BodyPublishers.ofString("{}"));
        var discard = HttpResponse.BodyHandlers.discarding();
        assertEquals(401, http.send(req.build(), discard).statusCode());
        req.header("Authorization","Bearer " + UUID.randomUUID());
        assertEquals(401, http.send(req.build(), discard).statusCode());
        req.setHeader("Authorization","Bearer " + TOKEN).header("Origin","https://invalid.example");
        assertEquals(403, http.send(req.build(), discard).statusCode());
    }

    @Test void protocol() {
        verify("http://127.0.0.1:" + port, TOKEN, ID, false);
    }

    static void verify(String base, String token, String id, boolean live) {
        var transport = HttpClientStreamableHttpTransport.builder(base).endpoint("/mcp")
                .openConnectionOnStartup(false)
                .httpRequestCustomizer((b,m,u,body,ctx) -> b.header("Authorization","Bearer " + token)).build();
        try (var client = McpClient.sync(transport).requestTimeout(Duration.ofSeconds(15)).build()) {
            var info = client.initialize();
            assertEquals("db-mcp", info.serverInfo().name());
            System.out.println("MCP protocol " + info.protocolVersion());
            assertEquals(Set.of("list_database_assets","get_monitoring_summary","test_connection","get_instance_status"),
                    new HashSet<>(client.listTools().tools().stream().map(t -> t.name()).toList()));
            var list = client.callTool(new CallToolRequest("list_database_assets", Map.of()));
            assertTrue(list.structuredContent().toString().contains(id));
            var args = Map.<String,Object>of("asset_id",id);
            var snapshot = client.callTool(new CallToolRequest("get_monitoring_summary", args));
            assertEquals("UNKNOWN", ((Map<?,?>)snapshot.structuredContent()).get("status"));
            for (String tool : List.of("test_connection","get_instance_status")) {
                var result = client.callTool(new CallToolRequest(tool,args));
                if (live) {
                    assertFalse(result.isError());
                    assertEquals(true, ((Map<?,?>)result.structuredContent()).get("success"));
                    System.out.println(tool + " OK");
                } else assertTrue(result.isError());
            }
            assertTrue(client.callTool(new CallToolRequest("test_connection",
                    Map.of("asset_id", UUID.randomUUID().toString()))).isError());
        }
    }
}
