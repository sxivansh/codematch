package com.example.codematch.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByUsername(String username);

    List<Account> findTop50ByIdNotOrderById(long id);

    List<Account> findTop50BySampleTrueAndIdNotOrderById(long id);

    List<Account> findBySampleTrueOrderById();
}
