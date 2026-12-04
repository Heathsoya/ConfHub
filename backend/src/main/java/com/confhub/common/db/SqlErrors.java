package com.confhub.common.db;

import java.sql.SQLException;

public final class SqlErrors {

    private static final String UNIQUE_VIOLATION = "23505";

    private SqlErrors() {
    }

    public static boolean isUniqueViolation(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof SQLException sqlException
                    && UNIQUE_VIOLATION.equals(sqlException.getSQLState())) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    public static String rootMessage(Throwable throwable) {
        String message = throwable == null ? null : throwable.getMessage();
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof SQLException && current.getMessage() != null) {
                message = current.getMessage();
            }
            current = current.getCause();
        }
        return cleanDatabaseMessage(message);
    }

    private static String cleanDatabaseMessage(String message) {
        if (message == null) {
            return null;
        }
        String cleaned = message;
        int errorIndex = cleaned.indexOf("ERROR: ");
        if (errorIndex >= 0) {
            cleaned = cleaned.substring(errorIndex + "ERROR: ".length());
        }
        return cleaned.trim();
    }
}
