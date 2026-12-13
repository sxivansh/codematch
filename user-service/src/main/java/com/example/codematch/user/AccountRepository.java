package com.example.codematch.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByUsername(String username);

    Optional<Account> findByGithubId(long githubId);

    List<Account> findTop200ByGithubIdNotNullOrderByIdDesc();

    List<Account> findBySampleTrueOrderById();

    long countByGithubIdIsNullAndSampleFalse();

    Optional<Account> findFirstByGithubIdIsNullAndSampleFalseOrderById();
}
