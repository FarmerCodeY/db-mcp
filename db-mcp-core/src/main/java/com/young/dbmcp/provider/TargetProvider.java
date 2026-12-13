package com.young.dbmcp.provider;

import com.young.dbmcp.model.ConnectionTarget;
import java.security.Principal;
import java.util.UUID;

/** Host MUST authorize actor, tool and asset before resolving any credentials. */
@FunctionalInterface
public interface TargetProvider {
    ConnectionTarget authorizeAndResolve(Principal actor, String tool, UUID assetId);
}
