package com.formagest.common;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/** Petits utilitaires JDBC partagés. */
public final class Sql {

    private Sql() {
    }

    public static Long longOrNull(ResultSet rs, String column) throws SQLException {
        long value = rs.getLong(column);
        return rs.wasNull() ? null : value;
    }

    public static LocalDate date(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalDate.class);
    }

    public static LocalTime time(ResultSet rs, String column) throws SQLException {
        return rs.getObject(column, LocalTime.class);
    }

    public static LocalDateTime dateTime(ResultSet rs, String column) throws SQLException {
        Timestamp ts = rs.getTimestamp(column);
        return ts == null ? null : ts.toLocalDateTime();
    }

    public static String fullName(String firstName, String lastName) {
        if (firstName == null && lastName == null) {
            return null;
        }
        return ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
    }

    /** Valeur "%texte%" en minuscules pour un LIKE insensible à la casse, ou null si vide. Échappe % et _. */
    public static String likePattern(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String escaped = text.trim().toLowerCase()
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    public static boolean hasText(String text) {
        return text != null && !text.isBlank();
    }

    /** Construit une clause WHERE de façon incrémentale avec ses paramètres. */
    public static final class Where {
        private final StringBuilder sql = new StringBuilder();
        private final List<Object> args = new ArrayList<>();

        public Where and(String condition, Object... params) {
            sql.append(sql.length() == 0 ? " where " : " and ").append(condition);
            for (Object p : params) {
                args.add(p);
            }
            return this;
        }

        public String sql() {
            return sql.toString();
        }

        public Object[] args() {
            return args.toArray();
        }

        public Object[] argsWith(Object... extra) {
            List<Object> all = new ArrayList<>(args);
            for (Object e : extra) {
                all.add(e);
            }
            return all.toArray();
        }
    }
}
