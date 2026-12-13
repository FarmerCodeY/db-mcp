package com.young.dbmcp.boot;

import com.young.dbmcp.adapter.DatabaseAdapter;
import com.young.dbmcp.api.DatabaseMcp;
import com.young.dbmcp.gateway.DefaultDatabaseMcp;
import com.young.dbmcp.provider.AssetProvider;
import com.young.dbmcp.provider.TargetProvider;
import com.young.dbmcp.registry.DatabaseAdapterRegistry;
import com.young.dbmcp.registry.ToolRegistry;
import com.young.dbmcp.security.AccessPolicy;
import com.young.dbmcp.tool.DatabaseTool;
import com.young.dbmcp.tool.impl.ListAssetsTool;
import com.young.dbmcp.tool.impl.LiveDiagnosticTool;
import com.young.dbmcp.tool.impl.MonitoringSummaryTool;
import com.young.dbmcp.tool.MetadataTool;
import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;

@AutoConfiguration
@ConditionalOnProperty(prefix = "db-mcp", name = "enabled", havingValue = "true")
@Import(McpHttpConfiguration.class)
public class DatabaseMcpAutoConfiguration {
    @Bean
    DatabaseAdapterRegistry databaseAdapterRegistry(List<DatabaseAdapter> adapters) {
        return new DatabaseAdapterRegistry(adapters);
    }

    @Bean
    ToolRegistry databaseToolRegistry(AssetProvider assets, List<MetadataTool> extensions,
                                      DatabaseAdapterRegistry registry, ObjectProvider<TargetProvider> provider) {
        var tools = new ArrayList<DatabaseTool>(extensions);
        tools.add(new ListAssetsTool(assets));
        tools.add(new MonitoringSummaryTool(assets));
        provider.ifAvailable(targets -> tools.addAll(LiveDiagnosticTool.tools(registry, targets)));
        return new ToolRegistry(tools);
    }

    @Bean
    DatabaseMcp databaseMcp(ToolRegistry registry, AccessPolicy policy) {
        return new DefaultDatabaseMcp(registry, policy);
    }
}
