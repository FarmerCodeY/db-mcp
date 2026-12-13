package com.young.dbmcp.adapter;

import com.young.dbmcp.model.ConnectionTarget;
import com.young.dbmcp.model.DiagnosticResult;
public interface DatabaseAdapter {
    String engine();
    DiagnosticResult testConnection(ConnectionTarget target);
    DiagnosticResult instanceStatus(ConnectionTarget target);
}
