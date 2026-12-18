package com.atlantixpyce.spacebook.common;

import java.sql.SQLException;

public final class PostgresErrors {
    private PostgresErrors() {}

    public static boolean isExclusionViolation(Throwable ex) {
        for (Throwable t = ex; t != null; t = t.getCause()) {
            if (t instanceof SQLException sql && "23P01".equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }
}