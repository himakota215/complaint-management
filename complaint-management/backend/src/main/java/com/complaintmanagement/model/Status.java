package com.complaintmanagement.model;

import java.util.Map;
import java.util.Set;

public enum Status {
    NEW, ASSIGNED, IN_PROGRESS, PENDING_CUSTOMER, RESOLVED, CLOSED;

    // Allowed status moves (the workflow / state machine)
    private static final Map<Status, Set<Status>> ALLOWED = Map.of(
            NEW, Set.of(ASSIGNED, IN_PROGRESS),
            ASSIGNED, Set.of(IN_PROGRESS),
            IN_PROGRESS, Set.of(PENDING_CUSTOMER, RESOLVED),
            PENDING_CUSTOMER, Set.of(IN_PROGRESS, RESOLVED),
            RESOLVED, Set.of(CLOSED, IN_PROGRESS),
            CLOSED, Set.of()
    );

    public boolean canMoveTo(Status next) {
        return ALLOWED.get(this).contains(next);
    }

    public boolean isOpen() {
        return this != RESOLVED && this != CLOSED;
    }
}
