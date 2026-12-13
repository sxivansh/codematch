package com.example.codematch.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "accounts")
class Account {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Long id;
    @Column(nullable = false, unique = true, length = 30)
    String username;
    @Column(nullable = false)
    String passwordHash;
    @Column(nullable = false, length = 40)
    String displayName;
    @Column(nullable = false, length = 60)
    String headline = "";
    @Column(nullable = false, length = 300)
    String bio = "";
    @Column(nullable = false, length = 250)
    String skills = "";
    /** Other developer profiles, one URL per line. Entered by the person, so not verified. */
    @Column(nullable = false, length = 1100)
    String links = "";
    boolean sample;

    /** Set only for people who signed in with GitHub. */
    @Column(unique = true)
    Long githubId;
    String githubLogin;
    String avatarUrl;
    /** Private: never part of a profile that others can read. */
    String email;
    boolean emailOptIn;

    protected Account() {
    }

    Account(String username, String passwordHash, String displayName) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
    }

    boolean verified() {
        return githubId != null;
    }
}
