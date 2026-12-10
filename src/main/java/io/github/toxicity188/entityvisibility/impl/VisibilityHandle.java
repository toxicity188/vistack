/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility.impl;

import io.github.toxicity188.entityvisibility.api.EntityVisibility;
import io.github.toxicity188.entityvisibility.mixin.ChunkMapAccess;
import io.github.toxicity188.entityvisibility.mixin.TrackerAccess;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

// Levels returned by entities are owned by the server.
@SuppressWarnings("resource")
@org.jspecify.annotations.NullMarked
public record VisibilityHandle(String owner) implements EntityVisibility {
    public VisibilityHandle {
        if (owner.isBlank()) throw new IllegalArgumentException("Blank visibility owner");
    }

    public static VisibilityState checked(ServerPlayer player, Entity entity) {
        var server = player.level().getServer();
        if (!server.isSameThread()) throw new IllegalStateException("Visibility requires the server thread");
        if (!(entity.level() instanceof ServerLevel level) || level.getServer() != server
                || entity.isRemoved() || disconnected(player)
                || entity instanceof ServerPlayer target && disconnected(target)) {
            throw new IllegalArgumentException("Visibility requires live objects on the same server");
        }
        return Viewer.state(player);
    }

    private static boolean disconnected(ServerPlayer player) {
        return player.isRemoved() || player.level().getServer().getPlayerList().getPlayer(player.getUUID()) != player
                || !player.connection.isAcceptingMessages();
    }

    @Override
    public boolean hide(ServerPlayer player, Entity entity) {
        var state = checked(player, entity);
        var id = entity.getUUID();
        boolean first = state.allows(id);
        if (player == entity || !state.add(id, owner)) return false;
        if (first) refresh(player, entity, false);
        return true;
    }

    @Override
    public boolean show(ServerPlayer player, Entity entity) {
        var state = checked(player, entity);
        var id = entity.getUUID();
        if (player == entity || !state.remove(id, owner)) return false;
        if (state.allows(id)) refresh(player, entity, true);
        return true;
    }

    @Override
    public boolean isHidden(ServerPlayer player, Entity entity) {
        var state = checked(player, entity);
        return player != entity && state.contains(entity.getUUID(), owner);
    }

    public static void refresh(ServerPlayer player, Entity entity, boolean show) {
        var level = player.level();
        if (level != entity.level()) return;
        var chunks = level.getChunkSource().chunkMap;
        var tracker = (TrackerAccess) ((ChunkMapAccess) chunks).entityvisibility$trackers().get(entity.getId());
        if (tracker == null || tracker.entityvisibility$entity() != entity) return;
        if (!show) tracker.entityvisibility$remove(player);
        else if (chunks.isChunkTracked(player, entity.chunkPosition().x(), entity.chunkPosition().z())) {
            tracker.entityvisibility$update(player);
        } else if (player.connection.chunkSender.isPending(entity.chunkPosition().pack())) {
            Viewer.state(player).awaitChunk(entity.chunkPosition(), entity.getUUID());
        }
    }
}
