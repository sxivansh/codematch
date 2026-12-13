package com.example.codematch.matching;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface PairingRepository extends JpaRepository<Pairing, Long> {
    boolean existsByUserAAndUserB(long userA, long userB);

    List<Pairing> findByUserAOrUserBOrderByIdDesc(long userA, long userB);
}
