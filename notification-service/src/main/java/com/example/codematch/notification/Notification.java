package com.example.codematch.notification;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** The unique constraint makes a redelivered Kafka message harmless. */
@Entity
@Table(name = "notifications", uniqueConstraints = @UniqueConstraint(columnNames = { "user_id", "other_id" }))
class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "user_id")
    long userId;
    @Column(name = "other_id")
    long otherId;
    Instant createdAt = Instant.now();

    protected Notification() {
    }

    Notification(long userId, long otherId) {
        this.userId = userId;
        this.otherId = otherId;
    }
}
