package com.exelynt.booking.entity;

/**
 * User roles in the system.
 * ADMIN: full CRUD on resources and reservations, can view all reservations.
 * USER: read resources, create/view own reservations only.
 */
public enum Role {
    ADMIN,
    USER
}
