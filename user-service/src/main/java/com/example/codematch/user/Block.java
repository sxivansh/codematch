package com.example.codematch.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** "Hide": the two people no longer see each other. A reason makes it a report. */
@Entity
@Table(name = "blocks", uniqueConstraints = @UniqueConstraint(columnNames = { "owner_id", "target_id" }))
class Block {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(name = "owner_id")
    long ownerId;
    @Column(name = "target_id")
    long targetId;
    @Column(length = 40)
    String reason;

    protected Block() {
    }

    Block(long ownerId, long targetId) {
        this.ownerId = ownerId;
        this.targetId = targetId;
    }
}
