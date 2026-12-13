package com.example.codematch.matching;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

interface SwipeRepository extends JpaRepository<Swipe, Long> {
    boolean existsByFromIdAndToId(long fromId, long toId);

    boolean existsByFromIdAndToIdAndLikedTrue(long fromId, long toId);

    List<Swipe> findByFromId(long fromId);
}
