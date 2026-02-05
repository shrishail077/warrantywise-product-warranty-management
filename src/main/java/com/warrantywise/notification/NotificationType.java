package com.warrantywise.notification;

/**
 * Categories of domain notifications emitted during claim and repair workflows.
 */
public enum NotificationType {
    CLAIM_SUBMITTED,
    CLAIM_UNDER_REVIEW,
    CLAIM_APPROVED,
    CLAIM_REJECTED,
    REPAIR_ASSIGNED,
    REPAIR_UPDATED,
    REPAIR_COMPLETED
}
