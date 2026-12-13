package com.example.codematch.user;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface BlockRepository extends JpaRepository<Block, Long> {
    Optional<Block> findByOwnerIdAndTargetId(long ownerId, long targetId);

    List<Block> findByOwnerIdOrTargetId(long ownerId, long targetId);

    long countByTargetIdAndReasonNotNull(long targetId);
}
