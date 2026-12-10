/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility.mixin;

import io.github.toxicity188.entityvisibility.impl.Viewer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
// Mixin loads this class; level references are borrowed from the server.
@SuppressWarnings({"unused", "resource"})
abstract class EntityMixin {
    @Inject(method = "setRemoved", at = @At("HEAD"))
    private void entityvisibility$forget(Entity.RemovalReason reason, CallbackInfo ci) {
        var entity = (Entity) (Object) this;
        if (!reason.shouldDestroy() || entity.isRemoved() || entity instanceof ServerPlayer) return;
        if (entity.level() instanceof ServerLevel level) {
            for (var viewer : level.getServer().getPlayerList().getPlayers()) {
                Viewer.state(viewer).forget(entity.getUUID());
            }
        }
    }
}
