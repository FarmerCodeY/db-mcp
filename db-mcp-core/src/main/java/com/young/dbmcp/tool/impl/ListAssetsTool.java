package com.young.dbmcp.tool.impl;

import com.young.dbmcp.provider.AssetProvider;
import com.young.dbmcp.tool.MetadataTool;
import java.util.Map;
import java.util.UUID;

public record ListAssetsTool(AssetProvider assets) implements MetadataTool {
    public String name() { return "list_database_assets"; }
    public String description() { return "列出平台最近登记的 100 个资产，不包含连接地址"; }

    public Object read(UUID ignored) {
        var all = assets.list();
        var items = all.stream().limit(100).map(a -> Map.of(
                "asset_id", a.id(), "name", a.name(), "engine", a.engineCode(),
                "environment", a.environment(), "node_count", a.nodeCount())).toList();
        return Map.of("assets", items, "total", all.size(), "truncated", all.size() > items.size());
    }
}
