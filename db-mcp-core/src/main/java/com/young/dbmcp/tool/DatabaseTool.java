package com.young.dbmcp.tool;

import com.young.dbmcp.model.McpToolSummary;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.security.Principal;

public interface DatabaseTool {
    String name();
    String description();
    default boolean requiresAsset() { return false; }
    String riskLevel();
    Object execute(Principal actor, UUID assetId);

    default McpToolSummary definition() {
        var fields = requiresAsset()
                ? Map.of("asset_id", Map.of("type", "string", "format", "uuid"))
                : Map.of();
        return new McpToolSummary(name(), description(), riskLevel(), "ENABLED",
                Map.of("type", "object", "properties", fields,
                        "required", fields.keySet(), "additionalProperties", false));
    }

    default UUID validate(Map<String, Object> args) {
        if (!requiresAsset() && args.isEmpty()) return null;
        if (requiresAsset() && args.keySet().equals(Set.of("asset_id"))
                && args.get("asset_id") instanceof String value && value.length() == 36) {
            try {
                UUID id = UUID.fromString(value);
                if (id.toString().equalsIgnoreCase(value)) return id;
            } catch (IllegalArgumentException ignored) {
                // Return the same generic error without echoing arguments.
            }
        }
        throw new IllegalArgumentException("工具参数不符合声明");
    }
}
