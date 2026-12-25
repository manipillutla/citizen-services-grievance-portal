package com.civicportal.grievance.identity.service;
import java.time.Instant;
import java.util.UUID;
/** Delivery port; only a local synthetic demo adapter is implemented. */
public interface EmailSender {
    void passwordReset(UUID userId,String recipient,String token,Instant expires);
}
