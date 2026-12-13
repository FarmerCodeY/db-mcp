package com.young.dbmcp.mysql;

import com.young.dbmcp.gateway.DefaultDatabaseMcp;
import com.young.dbmcp.model.ConnectionTarget;
import com.young.dbmcp.registry.DatabaseAdapterRegistry;
import com.young.dbmcp.registry.ToolRegistry;
import com.young.dbmcp.tool.impl.LiveDiagnosticTool;
import java.sql.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MySqlAdapterTest {
    private final MySqlAdapter mysql = new MySqlAdapter();

    @Test void registryNormalizesAndRejectsAmbiguity() {
        var registry = new DatabaseAdapterRegistry(List.of(mysql));
        assertSame(mysql, registry.resolve(" mysql "));
        assertThrows(IllegalArgumentException.class, () -> registry.resolve("POSTGRESQL"));
        assertThrows(IllegalStateException.class, () -> new DatabaseAdapterRegistry(List.of(mysql,mysql)));
    }

    @Test void hidesCredentialsAndRejectsJdbcOptions() {
        String value = UUID.randomUUID().toString();
        var target = new ConnectionTarget("MYSQL", "localhost", 3306, "monitor", value);
        assertFalse(target.toString().contains(value));
        assertThrows(IllegalArgumentException.class,
                () -> new ConnectionTarget("MYSQL", "localhost/?opt=true", 3306, "monitor", value));
    }

    @Test void redactsDatabaseFailures() {
        assertEquals("AUTH_FAILED", MySqlAdapter.classify(new SQLException("private", "28000",1045)));
        assertEquals("TIMEOUT", MySqlAdapter.classify(new SQLTimeoutException()));
        assertEquals("CONNECTION_FAILED", MySqlAdapter.classify(new SQLException("private","08001")));
        assertEquals("QUERY_FAILED", MySqlAdapter.classify(new SQLException("private","42000")));
    }

    @Test void restrictsTargetBeforeConnecting() {
        var tools = LiveDiagnosticTool.tools(new DatabaseAdapterRegistry(List.of(mysql)),
                (actor, tool, asset) -> { throw new SecurityException(); });
        var gateway = new DefaultDatabaseMcp(new ToolRegistry(tools), actor -> {});
        assertEquals(2, gateway.catalog(() -> "test").size());
        for (var tool : tools) {
            assertEquals("L1", tool.riskLevel());
            assertThrows(IllegalArgumentException.class, () -> gateway.call(() -> "test",tool.name(), Map.of("sql","x")));
            assertThrows(SecurityException.class, () -> gateway.call(() -> "test",tool.name(),
                    Map.of("asset_id", UUID.randomUUID().toString())));
        }
    }
}
