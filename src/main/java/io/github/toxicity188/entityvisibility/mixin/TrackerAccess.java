package io.github.toxicity188.entityvisibility.mixin;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(targets = "net.minecraft.server.level.ChunkMap$TrackedEntity")
public interface TrackerAccess {
    @Accessor("entity") Entity entityvisibility$entity();
    @Invoker("updatePlayer") void entityvisibility$update(ServerPlayer player);
    @Invoker("removePlayer") void entityvisibility$remove(ServerPlayer player);
}
