package io.github.toxicity188.entityvisibility.impl;

import net.minecraft.server.level.ServerPlayer;

public interface Viewer {
    VisibilityState entityvisibility$state();
    void entityvisibility$reset();

    static VisibilityState state(ServerPlayer player) {
        return ((Viewer) player).entityvisibility$state();
    }
}
