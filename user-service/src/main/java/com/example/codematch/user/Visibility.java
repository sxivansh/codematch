package com.example.codematch.user;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

/**
 * Who may see whom. Sample profiles are visible to everyone. A real profile is visible only between
 * people who signed in with GitHub, unless one hid the other or three people reported it.
 */
@Component
class Visibility {

    static final int REPORT_LIMIT = 3;

    private final BlockRepository blocks;

    Visibility(BlockRepository blocks) {
        this.blocks = blocks;
    }

    Set<Long> hiddenFrom(long userId) {
        return blocks.findByOwnerIdOrTargetId(userId, userId).stream()
                .map(b -> b.ownerId == userId ? b.targetId : b.ownerId).collect(Collectors.toSet());
    }

    boolean canSee(Account viewer, Account other, Set<Long> hidden) {
        if (other.id.equals(viewer.id) || hidden.contains(other.id)) {
            return false;
        }
        if (other.sample) {
            return true;
        }
        return viewer.verified() && other.verified()
                && blocks.countByTargetIdAndReasonNotNull(other.id) < REPORT_LIMIT;
    }
}
