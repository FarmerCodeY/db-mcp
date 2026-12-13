package com.young.dbmcp.registry;

import com.young.dbmcp.adapter.DatabaseAdapter;
import java.util.*;

public final class DatabaseAdapterRegistry {
    private final Map<String, DatabaseAdapter> adapters;

    public DatabaseAdapterRegistry(Collection<DatabaseAdapter> plugins) {
        Map<String, DatabaseAdapter> entries = new HashMap<>();
        for (var adapter : plugins) {
            String key = normalize(adapter.engine());
            if (entries.putIfAbsent(key, adapter) != null)
                throw new IllegalStateException("Duplicate database adapter: " + key);
        }
        adapters = Map.copyOf(entries);
    }

    private static String normalize(String engine) {
        if (engine == null || engine.isBlank()) throw new IllegalArgumentException("Missing engine");
        return engine.strip().toUpperCase(Locale.ROOT);
    }

    public DatabaseAdapter resolve(String engine) {
        var adapter = adapters.get(normalize(engine));
        if (adapter == null) throw new IllegalArgumentException("Unsupported database engine");
        return adapter;
    }

    public Set<String> engines() { return adapters.keySet(); }
}
