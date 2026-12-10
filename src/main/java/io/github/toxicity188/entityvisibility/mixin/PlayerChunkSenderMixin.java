/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility.mixin;

import io.github.toxicity188.entityvisibility.impl.Viewer;
import io.github.toxicity188.entityvisibility.impl.VisibilityHandle;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.PlayerChunkSender;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerChunkSender.class)
// Loaded by entityvisibility.mixins.json.
@SuppressWarnings("unused")
abstract class PlayerChunkSenderMixin {
    @Inject(method = "sendChunk", at = @At("RETURN"))
    private static void entityvisibility$sent(ServerGamePacketListenerImpl connection, ServerLevel level,
                                             LevelChunk chunk, CallbackInfo ci) {
        var viewer = connection.getPlayer();
        var state = Viewer.state(viewer);
        var waiting = state.takeChunk(chunk.getPos());
        if (waiting.isEmpty()) return;
        for (var id : waiting) {
            var entity = level.getEntity(id);
            if (entity != null && !entity.isRemoved() && state.allows(id)
                    && entity.chunkPosition().equals(chunk.getPos())) {
                VisibilityHandle.refresh(viewer, entity, true);
            }
        }
    }

    @Inject(method = "dropChunk", at = @At("HEAD"))
    private void entityvisibility$drop(ServerPlayer player, ChunkPos pos, CallbackInfo ci) {
        Viewer.state(player).takeChunk(pos);
    }
}
