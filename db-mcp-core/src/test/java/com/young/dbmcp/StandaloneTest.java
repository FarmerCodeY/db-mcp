package com.young.dbmcp;

import com.young.dbmcp.api.DatabaseMcp;
import com.young.dbmcp.exception.UnknownToolException;
import com.young.dbmcp.provider.AssetProvider;
import java.security.Principal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class StandaloneTest {
    private final UUID id = UUID.randomUUID();
    private final Principal reader = () -> "reader";
    private final DatabaseMcp client = DatabaseMcp.create(new AssetProvider() {
        public List<Asset> list() {
            return List.of(new Asset(id, "sample", "MYSQL", "DEV", 1));
        }
        public Snapshot get(UUID key) {
            assertEquals(id, key);
            return new Snapshot(true, "HEALTHY", List.of(new Endpoint("n1","Primary","HEALTHY",1L,null)));
        }
    }, actor -> { if (actor != reader) throw new SecurityException(); });

    @Test void usesOnlyProviderData() {
        assertEquals(2, client.catalog(reader).size());
        var list = (Map<?,?>) client.call(reader, "list_database_assets", Map.of());
        assertEquals(1, list.get("total"));
        var result = (Map<?,?>) client.call(reader, "get_monitoring_summary", Map.of("asset_id", id.toString()));
        assertEquals("HEALTHY", result.get("status"));
        assertEquals("TCP_SNAPSHOT", result.get("source"));
    }

    @Test void refusesUnauthorizedAndInvalidRequests() {
        assertThrows(SecurityException.class, () -> client.catalog(null));
        assertThrows(SecurityException.class, () -> client.call(null, "missing", Map.of()));
        assertThrows(UnknownToolException.class, () -> client.call(reader, "missing", Map.of()));
        assertThrows(IllegalArgumentException.class, () -> client.call(reader, "list_database_assets", Map.of("host","x")));
    }
}
