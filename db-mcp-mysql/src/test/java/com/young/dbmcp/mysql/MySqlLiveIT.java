package com.young.dbmcp.mysql;

import com.young.dbmcp.api.DatabaseMcp;
import com.young.dbmcp.gateway.DefaultDatabaseMcp;
import com.young.dbmcp.model.ConnectionTarget;
import com.young.dbmcp.model.DiagnosticResult;
import com.young.dbmcp.registry.DatabaseAdapterRegistry;
import com.young.dbmcp.registry.ToolRegistry;
import com.young.dbmcp.tool.impl.LiveDiagnosticTool;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MySqlLiveIT {
    @Test void verifyBothToolsAgainstLocalFixture() {
        var id = UUID.randomUUID();
        var target = new ConnectionTarget("MYSQL","127.0.0.1",Integer.parseInt(System.getenv("DBMCP_TEST_PORT")),
                "mcp_check",System.getenv("DBMCP_TEST_PASSWORD"));
        var registry = new DatabaseAdapterRegistry(List.of(new MySqlAdapter()));
        var tools = LiveDiagnosticTool.tools(registry, (actor, tool, key) -> {
            if (!id.equals(key)) throw new SecurityException();
            return target;
        });
        DatabaseMcp gateway = new DefaultDatabaseMcp(new ToolRegistry(tools), actor -> {
            if (actor == null) throw new SecurityException();
        });
        for (var tool : tools) {
            var result = (DiagnosticResult) gateway.call(() -> "local", tool.name(), Map.of("asset_id",id.toString()));
            System.out.println(tool.name() + " " + result.code() + " " + result.elapsedMs() + "ms");
            assertTrue(result.success());
            if (tool.name().equals("get_instance_status")) {
                assertEquals(Set.of("version","server_uuid","port","read_only","super_read_only"),result.details().keySet());
                assertEquals(3306, result.details().get("port"));
                UUID.fromString(result.details().get("server_uuid").toString());
                System.out.println("MySQL " + result.details().get("version"));
            }
        }
    }
}
