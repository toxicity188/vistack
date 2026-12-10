/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility.mixin;

import io.github.toxicity188.entityvisibility.impl.Viewer;
import io.github.toxicity188.entityvisibility.impl.VisibilityState;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerPlayer.class)
// Mixin loads this class; level references are borrowed from the server.
@SuppressWarnings({"unused", "resource"})
abstract class ServerPlayerMixin implements Viewer {
    @Unique private VisibilityState entityvisibility$requests = new VisibilityState();

    public VisibilityState entityvisibility$state() { return entityvisibility$requests; }

    public void entityvisibility$reset() { entityvisibility$requests = new VisibilityState(); }

    @Inject(method = "setServerLevel", at = @At("HEAD"))
    private void entityvisibility$level(ServerLevel level, CallbackInfo ci) {
        if (((ServerPlayer) (Object) this).level() != level) entityvisibility$requests.clearPending();
    }

    @Inject(method = "restoreFrom", at = @At("RETURN"))
    private void entityvisibility$restore(ServerPlayer oldPlayer, boolean restoreAll, CallbackInfo ci) {
        entityvisibility$requests = Viewer.state(oldPlayer);
        entityvisibility$requests.clearPending();
        ((Viewer) oldPlayer).entityvisibility$reset();
    }
}
