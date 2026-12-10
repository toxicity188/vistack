/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility.impl;

import net.minecraft.server.level.ServerPlayer;

public interface Viewer {
    VisibilityState entityvisibility$state();
    void entityvisibility$reset();

    static VisibilityState state(ServerPlayer player) {
        return ((Viewer) player).entityvisibility$state();
    }
}
