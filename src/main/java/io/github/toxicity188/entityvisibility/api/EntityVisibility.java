/*
 * This source file is part of vistack.
 * Copyright (c) 2026 toxicity188
 * Licensed under the MIT License.
 * See LICENSE file for the full license text.
 */

package io.github.toxicity188.entityvisibility.api;

import io.github.toxicity188.entityvisibility.impl.VisibilityHandle;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Controls one owner's visibility requests for a viewer's current login session.
 * All arguments must be non-null. Viewer operations require the server thread
 * and throw IllegalStateException on another thread or IllegalArgumentException
 * for stale viewers, removed targets, disconnected players or different servers.
 * Live targets in other dimensions are accepted. Self requests have no effect.
 * Requests survive viewer respawn, dimension changes and temporary target unload.
 * Permanent target removal and player logout clear the corresponding requests.
 * Requests are never saved across server restarts.
 * <pre>{@code
 * var visibility = EntityVisibility.of("examplemod");
 * visibility.hide(viewer, target);
 * visibility.show(viewer, target);
 * }</pre>
 * @since 1.0.0
 */
public interface EntityVisibility {
    /** Returns a handle sharing ownership with handles for the same identifier.
     * @param modId stable, nonblank identifier
     * @return owner handle
     * @throws IllegalArgumentException for a blank identifier
     * @since 1.0.0
     */
    static EntityVisibility of(String modId) { return new VisibilityHandle(modId); }

    /** Registers a hide request.
     * @param player viewer
     * @param entity target
     * @return true if this owner added a request
     * @since 1.0.0
     */
    boolean hide(ServerPlayer player, Entity entity);

    /** Releases a request. Pairing depends on server tracking conditions.
     * @param player viewer
     * @param entity target
     * @return true if this owner removed a request
     * @since 1.0.0
     */
    boolean show(ServerPlayer player, Entity entity);

    /** Checks this owner's request.
     * @param player viewer
     * @param entity target
     * @return true if this owner hides the target
     * @since 1.0.0
     */
    boolean isHidden(ServerPlayer player, Entity entity);

    /** Checks the combined policy.
     * @param player viewer
     * @param entity target
     * @return true if all owners permit visibility, independent of actual pairing
     * @since 1.0.0
     */
    static boolean canSee(ServerPlayer player, Entity entity) {
        var state = VisibilityHandle.checked(player, entity);
        return player == entity || state.allows(entity.getUUID());
    }
}
