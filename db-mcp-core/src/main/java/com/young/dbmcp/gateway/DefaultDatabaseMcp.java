package com.young.dbmcp.gateway;

import com.young.dbmcp.api.DatabaseMcp;
import com.young.dbmcp.model.DiagnosticResult;
import com.young.dbmcp.model.McpToolSummary;
import com.young.dbmcp.registry.ToolRegistry;
import com.young.dbmcp.security.AccessPolicy;
import java.security.Principal;
import java.util.List;
import java.util.Map;

public record DefaultDatabaseMcp(ToolRegistry registry, AccessPolicy policy) implements DatabaseMcp {
    private static final System.Logger LOG = System.getLogger(DefaultDatabaseMcp.class.getName());

    public List<McpToolSummary> catalog(Principal actor) {
        policy.requireRead(actor);
        return registry.catalog();
    }

    public Object call(Principal actor, String name, Map<String, Object> arguments) {
        long start = System.nanoTime();
        String outcome = "DENIED";
        String toolName = "unknown";
        java.util.UUID id = null;
        try {
            policy.requireRead(actor);
            var tool = registry.resolve(name);
            toolName = tool.name();
            id = tool.validate(arguments);
            outcome = "FAILED";
            var result = tool.execute(actor, id);
            outcome = result instanceof DiagnosticResult r && !r.success() ? "FAILED" : "OK";
            return result;
        } finally {
            LOG.log(System.Logger.Level.INFO, "mcp actor={0} tool={1} outcome={2} elapsedMs={3} asset={4}",
                    actor == null ? "anonymous" : actor.getName().replaceAll("[\\r\\n]", "_"),
                    toolName, outcome, (System.nanoTime() - start) / 1_000_000, id);
        }
    }
}
