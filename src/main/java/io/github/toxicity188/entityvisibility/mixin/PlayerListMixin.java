/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility.mixin;

import io.github.toxicity188.entityvisibility.impl.Viewer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerList.class)
// Mixin loads this class; level references are borrowed from the server.
@SuppressWarnings({"unused", "resource"})
abstract class PlayerListMixin {
    @Inject(method = "remove", at = @At("HEAD"))
    private void entityvisibility$logout(ServerPlayer player, CallbackInfo ci) {
        ((Viewer) player).entityvisibility$reset();
        for (var viewer : player.level().getServer().getPlayerList().getPlayers()) {
            Viewer.state(viewer).forget(player.getUUID());
        }
    }
}
