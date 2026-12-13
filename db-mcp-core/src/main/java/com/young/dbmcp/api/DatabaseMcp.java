package com.young.dbmcp.api;

import com.young.dbmcp.gateway.DefaultDatabaseMcp;
import com.young.dbmcp.model.McpToolSummary;
import com.young.dbmcp.provider.AssetProvider;
import com.young.dbmcp.registry.ToolRegistry;
import com.young.dbmcp.security.AccessPolicy;
import com.young.dbmcp.tool.impl.ListAssetsTool;
import com.young.dbmcp.tool.impl.MonitoringSummaryTool;
import java.security.Principal;
import java.util.List;
import java.util.Map;

public interface DatabaseMcp {
    List<McpToolSummary> catalog(Principal actor);
    Object call(Principal actor, String name, Map<String, Object> arguments);

    static DatabaseMcp create(AssetProvider assets, AccessPolicy policy) {
        return new DefaultDatabaseMcp(new ToolRegistry(List.of(
                new ListAssetsTool(assets), new MonitoringSummaryTool(assets))), policy);
    }
}
