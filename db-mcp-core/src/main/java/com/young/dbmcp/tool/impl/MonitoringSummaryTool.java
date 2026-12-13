package com.young.dbmcp.tool.impl;

import com.young.dbmcp.provider.AssetProvider;
import com.young.dbmcp.tool.MetadataTool;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record MonitoringSummaryTool(AssetProvider assets) implements MetadataTool {
    public String name() { return "get_monitoring_summary"; }
    public String description() { return "读取最近的 TCP 可达性快照和登记角色，不代表实际主备或复制状态"; }
    public boolean requiresAsset() { return true; }

    public record Node(String name, String registeredRole, String status, Long latencyMs, Instant checkedAt) {}

    public Object read(UUID id) {
        var asset = assets.get(id);
        var nodes = asset.endpoints().stream().limit(100)
                .map(n -> new Node(n.name(), n.role(), n.status(), n.latencyMs(), n.lastCheckedAt())).toList();
        return Map.of("asset_id", id, "source", "TCP_SNAPSHOT", "monitoring_enabled", asset.monitoringEnabled(),
                "status", asset.status(), "nodes", nodes, "truncated", nodes.size() < asset.endpoints().size());
    }
}
