package com.young.dbmcp.server.provider;

import com.young.dbmcp.model.ConnectionTarget;
import com.young.dbmcp.provider.AssetProvider;
import com.young.dbmcp.provider.TargetProvider;
import com.young.dbmcp.security.AccessPolicy;
import com.young.dbmcp.server.config.Inventory;
import java.security.Principal;
import java.util.*;
import org.springframework.stereotype.Component;

@Component
public record LocalInventoryProvider(Inventory inventory, AccessPolicy policy)
        implements AssetProvider, TargetProvider {

    public List<Asset> list() {
        return inventory.assets().entrySet().stream().sorted(Map.Entry.comparingByKey())
                .map(e -> new Asset(e.getKey(), e.getValue().name(), e.getValue().engine(),
                        e.getValue().environment(), 1)).toList();
    }

    public Snapshot get(UUID id) {
        var entry = requireAsset(id);
        return new Snapshot(false, "UNKNOWN",
                List.of(new Endpoint(entry.name(), "UNKNOWN", "UNKNOWN", null, null)));
    }

    public ConnectionTarget authorizeAndResolve(Principal actor, String tool, UUID id) {
        policy.requireRead(actor);
        if (!Set.of("test_connection", "get_instance_status").contains(tool)) throw new SecurityException();
        var entry = requireAsset(id);
        var secret = System.getenv(entry.passwordEnv());
        if (secret == null || secret.isBlank()) throw new SecurityException();
        return new ConnectionTarget(entry.engine(), entry.host(), entry.port(), entry.username(), secret);
    }

    private Inventory.Entry requireAsset(UUID id) {
        var entry = inventory.assets().get(id);
        if (entry == null) throw new SecurityException();
        return entry;
    }
}
