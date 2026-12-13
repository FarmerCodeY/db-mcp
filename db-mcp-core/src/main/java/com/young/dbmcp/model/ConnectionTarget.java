package com.young.dbmcp.model;

/** Trusted, host-resolved target. Never serialize this object into tool results. */
public record ConnectionTarget(String engine, String host, int port, String username, String password) {
    public ConnectionTarget {
        if (engine == null || engine.isBlank() || port < 1 || port > 65535 ||
                host == null || host.length() > 253 || !host.matches("[A-Za-z0-9][A-Za-z0-9.-]*") ||
                username == null || username.isBlank() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Invalid connection target");
        }
    }

    @Override public String toString() { return "ConnectionTarget[redacted]"; }
}
