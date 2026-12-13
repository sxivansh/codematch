package com.example.codematch.user;

import java.util.UUID;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/** Invented people, clearly marked as samples. Nobody can sign in as them. */
@Component
@ConditionalOnProperty(name = "codematch.sample-data", havingValue = "true")
class SampleProfiles implements ApplicationRunner {

    private final AccountRepository accounts;
    private final PasswordEncoder passwords;

    SampleProfiles(AccountRepository accounts, PasswordEncoder passwords) {
        this.accounts = accounts;
        this.passwords = passwords;
    }

    @Override
    public void run(ApplicationArguments args) {
        add("sample_asha", "Asha", "Backend developer", "Builds payment APIs. Looking for an open-source partner.", "Java,Kafka,PostgreSQL");
        add("sample_kabir", "Kabir", "Frontend developer", "Cares about small details and fast pages.", "React,TypeScript,CSS");
        add("sample_meera", "Meera", "Platform engineer", "Likes quiet deploys and readable dashboards.", "Docker,Go,Grafana");
        add("sample_dev", "Dev", "Mobile developer", "Ships small apps on weekends.", "Kotlin,Swift");
        add("sample_nila", "Nila", "Data engineer", "Turns messy logs into tables people trust.", "Python,Spark,SQL");
    }

    private void add(String username, String name, String headline, String bio, String skills) {
        if (accounts.findByUsername(username).isPresent()) {
            return;
        }
        Account account = new Account(username, passwords.encode(UUID.randomUUID().toString()), name);
        account.headline = headline;
        account.bio = bio;
        account.skills = skills;
        account.sample = true;
        accounts.save(account);
    }
}
