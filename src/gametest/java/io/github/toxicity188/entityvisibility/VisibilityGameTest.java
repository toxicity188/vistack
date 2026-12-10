/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility;

import io.github.toxicity188.entityvisibility.api.EntityVisibility;
import io.github.toxicity188.entityvisibility.mixin.ChunkMapAccess;
import io.github.toxicity188.entityvisibility.mixin.TrackerAccess;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.Level;

import static java.util.Objects.requireNonNull;

import java.util.ArrayList;
import java.util.concurrent.CompletableFuture;

// Fabric discovers annotated tests. Minecraft owns all level references.
@SuppressWarnings({"unused", "resource"})
public class VisibilityGameTest {
    // Unlike unregistered mock players, this fixture joins the server player list.
    @SuppressWarnings("removal")
    private static ServerPlayer connectedPlayer(GameTestHelper test) {
        return test.makeMockServerPlayerInLevel();
    }

    private static boolean paired(ServerPlayer viewer, Entity entity) {
        var tracked = new ArrayList<Entity>();
        viewer.level().getChunkSource().chunkMap.forEachEntityTrackedBy(viewer, tracked::add);
        return tracked.contains(entity);
    }

    @GameTest(maxTicks = 400)
    public void ordinaryChunkEntry(GameTestHelper test) {
        var viewer = connectedPlayer(test);
        var target = test.spawn(EntityTypes.ARMOR_STAND, BlockPos.ZERO);
        target.setNoGravity(true);
        viewer.setNoGravity(true);
        var owner = EntityVisibility.of("entry");
        owner.hide(viewer, target);
        viewer.snapTo(target.position());
        viewer.level().getChunkSource().move(viewer);
        var chunk = target.chunkPosition();
        test.assertTrue(!viewer.level().getChunkSource().chunkMap.isChunkTracked(viewer, chunk.x(), chunk.z()),
                "new viewer has not received target chunk");
        test.assertTrue(owner.show(viewer, target) && !paired(viewer, target), "show before first chunk send");
        test.onEachTick(() -> {
            viewer.connection.chunkSender.onChunkBatchReceivedByClient(64);
            viewer.connection.chunkSender.sendNextChunks(viewer);
        });
        test.succeedWhen(() -> {
            test.assertTrue(paired(viewer, target), "ordinary tracking paired the viewer");
            owner.hide(viewer, target);
            test.assertTrue(!paired(viewer, target), "ordinary viewer unpaired");
            owner.show(viewer, target);
            test.assertTrue(paired(viewer, target), "ordinary viewer paired again");
        });
    }

    @GameTest
    public void playerTargetsAndDimensions(GameTestHelper test) {
        var viewer = connectedPlayer(test);
        var target = connectedPlayer(test);
        var owner = EntityVisibility.of("players");
        var level = viewer.level();
        var vehicle = test.spawn(EntityTypes.ARMOR_STAND, BlockPos.ZERO);
        viewer.startRiding(vehicle, true, false);
        owner.hide(viewer, vehicle);
        owner.show(viewer, vehicle);
        test.assertTrue(viewer.getVehicle() == vehicle, "rider remains mounted");
        viewer.stopRiding();
        var restricted = new ArmorStand(level, viewer.getX(), viewer.getY(), viewer.getZ()) {
            @Override public boolean broadcastToPlayer(@org.jspecify.annotations.NonNull ServerPlayer player) { return false; }
        };
        level.addFreshEntity(restricted);
        viewer.setChunkTrackingView(ChunkTrackingView.of(restricted.chunkPosition(), 2));
        owner.hide(viewer, restricted);
        owner.show(viewer, restricted);
        test.assertTrue(!paired(viewer, restricted), "entity visibility override preserved");
        owner.hide(viewer, target);
        var replacement = level.getServer().getPlayerList().respawn(target, true, Entity.RemovalReason.DISCARDED);
        test.assertTrue(owner.isHidden(viewer, replacement), "player target survives respawn");
        level.getServer().getPlayerList().remove(replacement);
        var reused = requireNonNull(EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND));
        reused.setUUID(replacement.getUUID());
        test.assertTrue(level.addFreshEntity(reused) && !owner.isHidden(viewer, reused), "logout clears target UUID");
        var nether = requireNonNull(level.getServer().getLevel(Level.NETHER));
        var distant = requireNonNull(EntityTypes.ARMOR_STAND.create(nether, EntitySpawnReason.COMMAND));
        test.assertTrue(nether.addFreshEntity(distant), "target in another dimension");
        test.assertTrue(owner.hide(viewer, distant) && owner.isHidden(viewer, distant), "cross-dimension ownership");
        test.assertTrue(owner.show(viewer, distant), "cross-dimension release");
        distant.discard();
        test.succeed();
    }

    @GameTest(maxTicks = 800)
    public void independentViewers(GameTestHelper test) {
        var viewer = connectedPlayer(test);
        var observer = connectedPlayer(test);
        var target = test.spawn(EntityTypes.ARMOR_STAND, BlockPos.ZERO);
        var interaction = test.spawn(EntityTypes.INTERACTION, BlockPos.ZERO);
        viewer.snapTo(target.position());
        viewer.level().getChunkSource().move(viewer);
        viewer.setNoGravity(true);
        target.setNoGravity(true);
        interaction.startRiding(target, true, false);
        var first = EntityVisibility.of("first");
        var second = EntityVisibility.of("second");
        var sender = viewer.connection.chunkSender;
        test.onEachTick(() -> {
            sender.onChunkBatchReceivedByClient(64);
            sender.sendNextChunks(viewer);
        });
        var sequence = test.startSequence();
        sequence.thenWaitUntil(() -> test.assertTrue(paired(viewer, target), "initial ordinary pairing"));
        sequence.thenExecute(() -> {
            test.assertTrue(!first.hide(viewer, viewer), "self hide");
            test.assertTrue(!first.show(viewer, viewer) && EntityVisibility.canSee(viewer, viewer), "self show");
            test.assertTrue(CompletableFuture.supplyAsync(() -> {
                try {
                    first.hide(viewer, target);
                    return false;
                } catch (IllegalStateException expected) {
                    return true;
                }
            }).join(), "wrong thread rejected");
            test.assertTrue(first.hide(viewer, interaction), "hide passenger");
            test.assertTrue(first.hide(viewer, target), "hide vehicle");
            test.assertTrue(!first.hide(viewer, target), "duplicate hide");
            test.assertTrue(second.hide(viewer, target), "second owner");
            test.assertTrue(EntityVisibility.canSee(observer, target), "independent viewer");
            test.assertTrue(first.show(viewer, target) && !EntityVisibility.canSee(viewer, target), "remaining owner");
            test.assertTrue(second.show(viewer, target) && EntityVisibility.canSee(viewer, target), "last release");
            test.assertTrue(paired(viewer, target), "ready viewer paired");
            first.hide(viewer, target);
            test.assertTrue(!paired(viewer, target), "first hide unpaired");
            viewer.snapTo(target.getX() + 512, target.getY(), target.getZ());
            first.show(viewer, target);
            test.assertTrue(!paired(viewer, target), "untracked chunk remains unpaired");
            viewer.snapTo(target.position());
            test.assertTrue(first.show(viewer, interaction), "show passenger");
            test.assertTrue(interaction.getVehicle() == target, "server riding relation");
        });
        sequence.thenIdle(220);
        sequence.thenWaitUntil(() -> test.assertTrue(viewer.level().getChunkSource().chunkMap.isChunkTracked(
                viewer, target.chunkPosition().x(), target.chunkPosition().z()), "chunk ready after staging"));
        sequence.thenExecute(() -> {
            test.assertTrue(first.hide(viewer, target), "stationary hide");
            test.assertTrue(!paired(viewer, target), "long-lived target unpaired");
            first.show(viewer, target);
            test.assertTrue(paired(viewer, target), "stationary show after staging");
            first.hide(viewer, target);

            sender.markChunkPendingToSend(viewer.level().getChunkAt(target.blockPosition()));
            // Some chunk loaders keep their own sent set. Read the server's authoritative state.
            var chunk = target.chunkPosition();
            boolean chunkSent = viewer.level().getChunkSource().chunkMap.isChunkTracked(viewer, chunk.x(), chunk.z());
            first.show(viewer, target);
            test.assertTrue(paired(viewer, target) == chunkSent, "show respects chunk delivery");
            var chunks = (ChunkMapAccess) viewer.level().getChunkSource().chunkMap;
            var tracker = (TrackerAccess) chunks.entityvisibility$trackers().get(target.getId());
            tracker.entityvisibility$update(viewer);
            test.assertTrue(paired(viewer, target) == chunkSent, "tracker refresh respects chunk delivery");
            sender.onChunkBatchReceivedByClient(64);
            sender.sendNextChunks(viewer);
            test.assertTrue(!sender.isPending(target.chunkPosition().pack()), "server sent target chunk");
        });
        sequence.thenExecuteAfter(20, () -> {
            test.assertTrue(paired(viewer, target), "stationary pairing after chunk send");
            viewer.level().getChunkSource().chunkMap.forEachEntityTrackedBy(viewer, entity -> {
                if (entity == target) {
                    test.assertTrue(first.hide(viewer, target), "hide in tracking callback");
                    test.assertTrue(first.show(viewer, target), "show in tracking callback");
                }
            });
            test.assertTrue(paired(viewer, target), "pairing after tracking callback");
            viewer.snapTo(target.getX() + 512, target.getY(), target.getZ());
            viewer.level().getChunkSource().move(viewer);
        });
        sequence.thenExecuteAfter(20, () -> {
            test.assertTrue(!paired(viewer, target), "moving outside tracking range unpaired");
            first.hide(viewer, target);
            var list = viewer.level().getServer().getPlayerList();
            var replacement = list.respawn(viewer, true, Entity.RemovalReason.DISCARDED);
            test.assertTrue(first.isHidden(replacement, target), "viewer respawn retained ownership");
            target.discard();
            try {
                first.show(replacement, target);
                test.fail("removed target accepted");
            } catch (IllegalArgumentException expected) {
                var level = replacement.level();
                var recreated = requireNonNull(EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.COMMAND));
                recreated.setUUID(target.getUUID());
                test.assertTrue(level.addFreshEntity(recreated), "reuse permanently removed target UUID");
                test.assertTrue(!first.isHidden(replacement, recreated), "permanent removal cleared ownership");
                first.hide(replacement, recreated);
                recreated.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
                var reloaded = requireNonNull(EntityTypes.ARMOR_STAND.create(level, EntitySpawnReason.LOAD));
                reloaded.setUUID(recreated.getUUID());
                test.assertTrue(level.addFreshEntity(reloaded), "reload target");
                test.assertTrue(first.isHidden(replacement, reloaded), "unload retained ownership");
            }
            test.succeed();
        });
    }
}
