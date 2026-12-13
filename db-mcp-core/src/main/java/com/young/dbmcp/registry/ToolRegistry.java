package com.young.dbmcp.registry;

import com.young.dbmcp.exception.UnknownToolException;
import com.young.dbmcp.model.McpToolSummary;
import com.young.dbmcp.tool.DatabaseTool;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public class ToolRegistry {
    private final Map<String, DatabaseTool> tools = new TreeMap<>();

    public ToolRegistry(List<? extends DatabaseTool> plugins) {
        for (var tool : plugins) {
            if (!tool.name().matches("[a-z][a-z0-9_]{0,63}") ||
                    tools.putIfAbsent(tool.name(), tool) != null) {
                throw new IllegalStateException("Invalid or duplicate tool: " + tool.name());
            }
        }
    }

    public List<McpToolSummary> catalog() {
        return tools.values().stream().map(DatabaseTool::definition).toList();
    }

    public DatabaseTool resolve(String name) {
        var tool = tools.get(name);
        if (tool == null) throw new UnknownToolException("工具不存在");
        return tool;
    }
}
