package com.young.dbmcp.provider;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Host-owned data source. Do not include credentials or connection strings. */
public interface AssetProvider {
    List<Asset> list();
    Snapshot get(UUID id);

    record Asset(UUID id, String name, String engineCode, String environment, int nodeCount) {}
    record Snapshot(boolean monitoringEnabled, String status, List<Endpoint> endpoints) {}
    record Endpoint(String name, String role, String status, Long latencyMs, Instant lastCheckedAt) {}
}
