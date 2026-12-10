/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility.impl;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class VisibilityState {
    private Map<UUID, Set<String>> requests;
    private Map<ChunkPos, Set<UUID>> pending;

    void awaitChunk(ChunkPos chunk, UUID id) {
        if (pending == null) pending = new HashMap<>();
        pending.computeIfAbsent(chunk, ignored -> new HashSet<>()).add(id);
    }

    public Set<UUID> takeChunk(ChunkPos chunk) {
        if (pending == null) return Set.of();
        var waiting = pending.remove(chunk);
        if (pending.isEmpty()) pending = null;
        return waiting == null ? Set.of() : waiting;
    }

    public void clearPending() { pending = null; }

    private void cancel(UUID id) {
        if (pending == null) return;
        pending.values().removeIf(ids -> ids.remove(id) && ids.isEmpty());
        if (pending.isEmpty()) pending = null;
    }

    public boolean allows(UUID id) { return requests == null || !requests.containsKey(id); }

    public boolean allowsTracking(Entity entity) {
        if (requests == null && pending == null) return true;
        var id = entity.getUUID();
        if (!allows(id)) return false;
        if (pending == null) return true;
        var waiting = pending.get(entity.chunkPosition());
        return waiting == null || !waiting.contains(id);
    }

    boolean contains(UUID id, String owner) {
        return requests != null && requests.getOrDefault(id, Set.of()).contains(owner);
    }

    boolean add(UUID id, String owner) {
        cancel(id);
        if (requests == null) requests = new HashMap<>();
        return requests.computeIfAbsent(id, ignored -> new HashSet<>()).add(owner);
    }

    boolean remove(UUID id, String owner) {
        if (requests == null) return false;
        var owners = requests.get(id);
        if (owners == null || !owners.remove(owner)) return false;
        if (owners.isEmpty()) forget(id);
        return true;
    }

    public void forget(UUID id) {
        cancel(id);
        if (requests == null) return;
        requests.remove(id);
        if (requests.isEmpty()) requests = null;
    }
}
