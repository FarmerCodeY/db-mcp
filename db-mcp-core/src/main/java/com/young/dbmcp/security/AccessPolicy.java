package com.young.dbmcp.security;

import java.security.Principal;

/** Full read access to this provider's inventory. Throw on denial. */
@FunctionalInterface
public interface AccessPolicy {
    void requireRead(Principal actor);
}
