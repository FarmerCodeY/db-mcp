package com.young.dbmcp.tool;

import java.security.Principal;
import java.util.UUID;

public interface MetadataTool extends DatabaseTool {
    Object read(UUID assetId);
    default String riskLevel() { return "L0"; }
    default Object execute(Principal actor, UUID assetId) { return read(assetId); }
}
