/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.world.entity.decoration.ArmorStand;

import java.util.UUID;

import static java.util.Objects.requireNonNull;

// The Fabric client GameTest API is experimental in 26.4.
@SuppressWarnings("UnstableApiUsage")
public final class VisibilityClientTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        String address = "127.0.0.1:25566";
        context.runOnClient(client -> ConnectScreen.startConnecting(new TitleScreen(), client,
                ServerAddress.parseString(address), new ServerData("vistack", address, ServerData.Type.OTHER), false, null));
        context.waitFor(client -> client.player != null && client.level != null, 1200);
        context.waitFor(client -> client.player != null && client.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER), 1200);
        String tag = "vistack_" + UUID.randomUUID().toString().replace("-", "");
        String selector = "@e[tag=" + tag + ",limit=1]";
        context.runOnClient(client -> requireNonNull(client.player, "Disconnected test client").connection.sendCommand(
                "summon minecraft:armor_stand ~ ~ ~2 {Tags:[\"" + tag + "\"],CustomName:'" + tag + "',NoGravity:1b}"));
        try {
            context.waitFor(client -> client.level != null && findProbe(client.level, tag) != null, 400);
            int id = context.computeOnClient(client -> requireNonNull(findProbe(requireNonNull(client.level), tag), "Missing test armor stand").getId());
            String toggle = "vistack toggle @s " + selector;
            context.runOnClient(client -> requireNonNull(client.player, "Disconnected test client").connection.sendCommand(toggle));
            context.waitFor(client -> client.level != null && client.level.getEntity(id) == null, 400);
            context.runOnClient(client -> requireNonNull(client.player, "Disconnected test client").connection.sendCommand(toggle));
            context.waitFor(client -> client.level != null && client.level.getEntity(id) != null, 400);
        } finally {
            context.runOnClient(client -> requireNonNull(client.player, "Disconnected test client").connection.sendCommand("kill " + selector));
            context.runOnClient(client -> client.disconnect(new TitleScreen(), false));
        }
    }

    private static @org.jspecify.annotations.Nullable ArmorStand findProbe(net.minecraft.client.multiplayer.ClientLevel level, String name) {
        for (var entity : level.entitiesForRendering()) {
            if (entity instanceof ArmorStand stand && stand.hasCustomName() && stand.getName().getString().equals(name)) return stand;
        }
        return null;
    }
}
