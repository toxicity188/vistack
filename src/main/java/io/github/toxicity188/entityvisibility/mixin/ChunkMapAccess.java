/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility.mixin;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.server.level.ChunkMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ChunkMap.class)
public interface ChunkMapAccess {
    @Accessor("entityMap") Int2ObjectMap<?> entityvisibility$trackers();
}
