package com.young.dbmcp.mysql;

import com.young.dbmcp.adapter.DatabaseAdapter;
import com.young.dbmcp.model.ConnectionTarget;
import com.young.dbmcp.model.DiagnosticResult;
import java.sql.*;
import java.time.Instant;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;

/** One short-lived JDBC session per check. No user-provided JDBC options or SQL. */
public final class MySqlAdapter implements DatabaseAdapter {
    private static final String STATUS = """
            SELECT @@version AS version, @@server_uuid AS server_uuid, @@port AS port,
                   @@global.read_only AS read_only, @@global.super_read_only AS super_read_only
            """;
    private final Semaphore permits = new Semaphore(4);

    public String engine() { return "MYSQL"; }
    public DiagnosticResult testConnection(ConnectionTarget target) { return check(target, false); }
    public DiagnosticResult instanceStatus(ConnectionTarget target) { return check(target, true); }

    private Connection connect(ConnectionTarget target) throws SQLException {
        Properties props = new Properties();
        props.setProperty("user", target.username());
        props.setProperty("password", target.password());
        props.setProperty("connectTimeout", "3000");
        props.setProperty("socketTimeout", "5000");
        props.setProperty("allowMultiQueries", "false");
        props.setProperty("allowLoadLocalInfile", "false");
        props.setProperty("sslMode", "127.0.0.1".equals(target.host()) ? "REQUIRED" : "VERIFY_IDENTITY");
        String url = "jdbc:mysql://" + target.host() + ":" + target.port() + "/";
        return DriverManager.getConnection(url, props);
    }

    private DiagnosticResult check(ConnectionTarget target, boolean status) {
        if (!engine().equalsIgnoreCase(target.engine().strip())) throw new IllegalArgumentException("Engine mismatch");
        long start = System.nanoTime();
        if (!permits.tryAcquire()) return result(start, "BUSY", Map.of());
        try (var connection = connect(target)) {
            connection.setReadOnly(true);
            try (var statement = connection.createStatement()) {
                statement.setQueryTimeout(3);
                try (var rows = statement.executeQuery(status ? STATUS : "SELECT 1")) {
                    if (!rows.next()) return result(start, "NO_DATA", Map.of());
                    if (!status) return result(start, rows.getInt(1) == 1 ? "OK" : "CHECK_FAILED", Map.of());
                    return result(start, "OK", Map.of(
                            "version", rows.getString("version"), "server_uuid", rows.getString("server_uuid"),
                            "port", rows.getInt("port"), "read_only", rows.getBoolean("read_only"),
                            "super_read_only", rows.getBoolean("super_read_only")));
                }
            }
        } catch (SQLException e) {
            return result(start, classify(e), Map.of());
        } finally {
            permits.release();
        }
    }

    static String classify(SQLException error) {
        if (error.getErrorCode() == 1045 || "28000".equals(error.getSQLState())) return "AUTH_FAILED";
        for (Throwable t = error; t != null; t = t.getCause()) {
            if (t instanceof SQLTimeoutException || t instanceof java.net.SocketTimeoutException) return "TIMEOUT";
            if (t instanceof javax.net.ssl.SSLException) return "TLS_FAILED";
        }
        return String.valueOf(error.getSQLState()).startsWith("08") ? "CONNECTION_FAILED" : "QUERY_FAILED";
    }

    private DiagnosticResult result(long start, String code, Map<String,Object> details) {
        return new DiagnosticResult(engine(), code.equals("OK"), code,
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start), Instant.now(), details);
    }
}
