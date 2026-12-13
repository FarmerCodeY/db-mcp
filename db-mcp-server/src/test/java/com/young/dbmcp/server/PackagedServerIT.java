package com.young.dbmcp.server;

import org.junit.jupiter.api.Test;

/** Opt-in: run only against a local example fixture with live MySQL. */
class PackagedServerIT {
    @Test void verifyJar() {
        ServerTest.verify("http://127.0.0.1:8090", System.getenv("DB_MCP_TOKEN"),
                "550e8400-e29b-41d4-a716-446655440000", true);
    }
}
