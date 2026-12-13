package com.young.dbmcp.model;

import java.time.Instant;
import java.util.Map;

public record DiagnosticResult(String engine, boolean success, String code, long elapsedMs,
                               Instant checkedAt, Map<String, Object> details) {
    public DiagnosticResult { details = Map.copyOf(details); }
}
