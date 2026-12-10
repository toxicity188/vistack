/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility;

import io.github.toxicity188.entityvisibility.api.EntityVisibility;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;

public final class VisibilityCommands implements DedicatedServerModInitializer {
    private static final EntityVisibility OWNER = EntityVisibility.of("entityvisibility_test");

    @Override
    public void onInitializeServer() {
        CommandRegistrationCallback.EVENT.register((dispatcher, _, _) ->
                dispatcher.register(Commands.literal("vistack")
                        .requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)))
                        .then(Commands.literal("toggle")
                                .then(Commands.argument("viewer", EntityArgument.player())
                                        .then(Commands.argument("target", EntityArgument.entity()).executes(context -> {
                                            var viewer = EntityArgument.getPlayer(context, "viewer");
                                            var target = EntityArgument.getEntity(context, "target");
                                            boolean changed = OWNER.isHidden(viewer, target)
                                                    ? OWNER.show(viewer, target) : OWNER.hide(viewer, target);
                                            boolean allowed = EntityVisibility.canSee(viewer, target);
                                            context.getSource().sendSuccess(() -> Component.literal(
                                                    viewer.getScoreboardName() + " / " + target.getUUID()
                                                    + " changed=" + changed + " canSee=" + allowed), false);
                                            return changed ? 1 : 0;
                                        }))))));
    }
}
