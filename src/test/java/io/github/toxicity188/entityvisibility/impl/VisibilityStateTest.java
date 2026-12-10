/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility.impl;

import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class VisibilityStateTest {
    @Test void pendingRequestsCancelIndependently() {
        var state = new VisibilityState();
        var chunk = new net.minecraft.world.level.ChunkPos(-1, 4);
        var hiddenAgain = UUID.randomUUID();
        var removed = UUID.randomUUID();
        var waiting = UUID.randomUUID();
        state.awaitChunk(chunk, hiddenAgain);
        state.awaitChunk(chunk, removed);
        state.awaitChunk(chunk, waiting);
        state.add(hiddenAgain, "owner");
        state.forget(removed);
        assertEquals(java.util.Set.of(waiting), state.takeChunk(chunk));
        assertTrue(state.takeChunk(chunk).isEmpty());
    }

    @Test void manyViewersKeepIndependentRequests() {
        var states = new VisibilityState[48];
        var ids = new UUID[512];
        java.util.Arrays.setAll(states, ignored -> new VisibilityState());
        java.util.Arrays.setAll(ids, ignored -> UUID.randomUUID());
        for (var state : states) {
            for (var id : ids) assertTrue(state.add(id, "owner"));
        }
        for (var state : states) {
            for (var id : ids) {
                assertFalse(state.allows(id));
                assertTrue(state.remove(id, "owner"));
                assertTrue(state.allows(id));
            }
        }
    }

    @Test void combinesOwnersUntilLastRelease() {
        var viewer = new VisibilityState();
        var other = new VisibilityState();
        var id = UUID.randomUUID();
        assertTrue(viewer.add(id, "a"));
        assertFalse(viewer.add(id, "a"));
        assertTrue(viewer.add(id, "b"));
        assertTrue(other.allows(id));
        assertTrue(viewer.remove(id, "a"));
        assertFalse(viewer.remove(id, "a"));
        assertFalse(viewer.allows(id));
        assertTrue(viewer.contains(id, "b"));
        assertTrue(viewer.remove(id, "b"));
        assertTrue(viewer.allows(id));
        viewer.add(id, "a");
        viewer.forget(id);
        assertTrue(viewer.allows(id));
    }
}
