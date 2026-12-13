package com.young.dbmcp.boot;

import com.young.dbmcp.api.DatabaseMcp;
import com.young.dbmcp.registry.ToolRegistry;
import com.young.dbmcp.security.AccessPolicy;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.Principal;
import io.modelcontextprotocol.common.McpTransportContext;
import io.modelcontextprotocol.json.McpJsonDefaults;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpStatelessSyncServer;
import io.modelcontextprotocol.server.transport.HttpServletStatelessServerTransport;
import io.modelcontextprotocol.spec.McpSchema;
import java.io.IOException;
import java.util.Map;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.web.servlet.ServletRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.servlet.FilterRegistrationBean;
import jakarta.servlet.Filter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnProperty(prefix = "db-mcp.http", name = "enabled", havingValue = "true")
class McpHttpConfiguration {
    @Bean
    FilterRegistrationBean<Filter> mcpAccessFilter(AccessPolicy policy) {
        Filter filter = (req, res, chain) -> {
            var actor = ((HttpServletRequest) req).getUserPrincipal();
            try {
                if (actor == null) throw new SecurityException();
                policy.requireRead(actor);
            } catch (RuntimeException denied) {
                ((HttpServletResponse) res).setStatus(403);
                return;
            }
            chain.doFilter(req, res);
        };
        var registration = new FilterRegistrationBean<>(filter);
        registration.addUrlPatterns("/mcp");
        return registration;
    }

    @Bean
    ServletRegistrationBean<HttpServletStatelessServerTransport> mcpTransport() {
        var transport = HttpServletStatelessServerTransport.builder()
                .messageEndpoint("/mcp")
                .maxRequestSize(65536)
                .contextExtractor(request -> McpTransportContext.create(Map.of("actor", request.getUserPrincipal())))
                .build();
        return new ServletRegistrationBean<>(transport, "/mcp");
    }

    @Bean(destroyMethod = "close")
    McpStatelessSyncServer databaseMcpServer(ServletRegistrationBean<HttpServletStatelessServerTransport> mcpTransport,
                                             ToolRegistry registry, DatabaseMcp gateway,
                                             ObjectMapper mapper) throws IOException {
        var server = McpServer.sync(mcpTransport.getServlet()).serverInfo("db-mcp", "0.1.0")
                .capabilities(McpSchema.ServerCapabilities.builder().tools(false).build());
        for (var entry : registry.catalog()) {
            if (!"ENABLED".equals(entry.status()) || !java.util.Set.of("L0", "L1").contains(entry.riskLevel())) continue;
            var tool = McpSchema.Tool.builder().name(entry.name()).description(entry.description())
                    .inputSchema(McpJsonDefaults.getMapper(), mapper.writeValueAsString(entry.inputSchema())).build();
            server.toolCall(tool, (context, request) -> {
                try {
                    var result = gateway.call((Principal) context.get("actor"), entry.name(),
                            request.arguments() == null ? Map.of() : request.arguments());
                    byte[] json = mapper.writeValueAsBytes(result);
                    if (json.length > 65536) return error("RESULT_TOO_LARGE");
                    return McpSchema.CallToolResult.builder().isError(false)
                            .addTextContent(new String(json, java.nio.charset.StandardCharsets.UTF_8))
                            .structuredContent(mapper.readTree(json)).build();
                } catch (IllegalArgumentException invalid) {
                    return error("INVALID_ARGUMENTS");
                } catch (IOException | RuntimeException failure) {
                    return error("TOOL_CALL_FAILED");
                }
            });
        }
        return server.build();
    }

    private static McpSchema.CallToolResult error(String code) {
        return McpSchema.CallToolResult.builder().isError(true).addTextContent(code).build();
    }
}
