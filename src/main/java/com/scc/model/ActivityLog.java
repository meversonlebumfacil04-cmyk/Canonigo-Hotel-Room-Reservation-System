package com.scc.model;

/** One audit-trail entry (immutable Java Record). */
public record ActivityLog(int id, int userId, String actionType, String description, String timestamp) {
}
