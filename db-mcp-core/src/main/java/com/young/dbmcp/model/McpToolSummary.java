package com.young.dbmcp.model;

import java.util.Map;

public record McpToolSummary(String name, String description, String riskLevel,
                             String status, Map<String, Object> inputSchema) {}
