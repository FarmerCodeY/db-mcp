package com.young.dbmcp.tool.impl;

import com.young.dbmcp.model.DiagnosticResult;
import com.young.dbmcp.provider.TargetProvider;
import com.young.dbmcp.registry.DatabaseAdapterRegistry;
import com.young.dbmcp.tool.DatabaseTool;
import java.security.Principal;
import java.util.List;
import java.util.UUID;

public final class LiveDiagnosticTool implements DatabaseTool {
    private final DatabaseAdapterRegistry registry;
    private final TargetProvider targets;
    private final boolean status;

    private LiveDiagnosticTool(DatabaseAdapterRegistry registry, TargetProvider targets, boolean status) {
        this.registry = registry;
        this.targets = targets;
        this.status = status;
    }

    public static List<DatabaseTool> tools(DatabaseAdapterRegistry registry, TargetProvider targets) {
        if (registry.engines().isEmpty()) throw new IllegalStateException("No database adapters registered");
        return List.of(new LiveDiagnosticTool(registry, targets, false), new LiveDiagnosticTool(registry, targets, true));
    }

    public String name() { return status ? "get_instance_status" : "test_connection"; }
    public String description() {
        return status ? "读取已授权数据库实例的版本及只读状态，不判断集群角色" : "验证已授权数据库实例的登录及只读查询";
    }
    public String riskLevel() { return "L1"; }
    public boolean requiresAsset() { return true; }

    public DiagnosticResult execute(Principal actor, UUID id) {
        var target = targets.authorizeAndResolve(actor, name(), id);
        var adapter = registry.resolve(target.engine());
        return status ? adapter.instanceStatus(target) : adapter.testConnection(target);
    }
}
