# vistack

vistack is a server-side Fabric library that lets mods hide real Minecraft entities from individual players. Multiple mods can hide the same entity independently. Vanilla clients can join without installing vistack.

## Installation

vistack targets Minecraft **26.4.1** and supports the **26.4** release line starting with **26.4**. Use Java **25** and Fabric Loader **0.20.1** or later. Place `vistack-1.1.0.jar` in the dedicated server's `mods/` directory. The Fabric mod ID is `entityvisibility`.

To compile another mod against a local build, run `./gradlew publishToMavenLocal` in this repository and add the following to the consumer's `build.gradle.kts`:

```kotlin
repositories { mavenLocal() }

dependencies {
    implementation("io.github.toxicity188.vistack:vistack:1.1.0")
}
```

Add `"entityvisibility": ">=1.0.0"` to the consumer's `fabric.mod.json` dependencies. To bundle vistack as a nested JAR, also add `include("io.github.toxicity188.vistack:vistack:1.0.0")` to the Gradle dependencies.

## Visibility API

```java
import io.github.toxicity188.entityvisibility.api.EntityVisibility;

// Use your mod ID so other mods can manage their own requests.
private static final EntityVisibility VISIBILITY = EntityVisibility.of("bettermodel");
```

| Call | Result |
| --- | --- |
| `EntityVisibility.of(modId)` | Returns a handle for a nonblank owner ID. Handles with the same ID share requests. |
| `VISIBILITY.hide(viewer, entity)` | Returns `true` when this owner adds a request. The first owner to hide the target stops tracking it for this viewer. |
| `VISIBILITY.show(viewer, entity)` | Returns `true` when this owner removes its request. Tracking can resume once the last owner releases the target and server conditions permit it. |
| `VISIBILITY.isHidden(viewer, entity)` | Returns whether this owner has a request for this viewer and target. |
| `EntityVisibility.canSee(viewer, entity)` | Returns whether all owners allow visibility. The client may still be out of range or waiting for the target's chunk. |

All arguments must be non-null. Call viewer operations on the server thread with a connected `ServerPlayer` and a live `Entity` from the same server. A wrong-thread call throws `IllegalStateException`. Removed targets, disconnected players, and objects from different servers cause `IllegalArgumentException`. A viewer always sees itself under this policy, and self hide/show calls return `false`.

Requests follow the target UUID through temporary unloads and dimension changes, and survive viewer respawn. Permanent target removal, player logout, and server shutdown clear the corresponding state. Hiding affects tracking only. Damage, collision, server-side riding relationships, and the player list retain their usual behavior.

For a BetterModel-style hitbox, hide the Interaction before its ArmorStand and show the ArmorStand first. Each call affects one entity. The pair of calls is not atomic.

```java
VISIBILITY.hide(viewer, interaction);
VISIBILITY.hide(viewer, armorStand);

// When the hitbox should become visible again:
VISIBILITY.show(viewer, armorStand);
VISIBILITY.show(viewer, interaction);
```

## Build and test

With JDK 25, run `./gradlew build javadoc` (use `gradlew.bat` on Windows). The server JAR is written to `build/libs/vistack-1.1.0.jar`. Run `./gradlew runGameTest` for the server tracking tests.

To try the API in game:

1. Run `./gradlew runManualServer --console=plain`. On first launch, review the Minecraft EULA and set `eula=true` in `run/manual-server-26.4/eula.txt` if you agree, then restart the server.
2. Join `127.0.0.1:25566` from a Minecraft 26.4.1 client. In the server console, run `op @a[name=Player0,limit=1]`, substituting the connected player's name.
3. Run the following commands in chat. Repeat the second command to show the same stand again. Replace `@s` with another connected player's name to test that viewer independently.

```mcfunction
/summon minecraft:armor_stand ~ ~ ~2 {Tags:["vistack_manual"],NoGravity:1b}
/vistack toggle @s @e[tag=vistack_manual,sort=nearest,limit=1]
```

Remove the stand with `/kill @e[tag=vistack_manual]`. The toggle command belongs to the test mod. With the manual server running and `Player0` granted operator access, `./gradlew -PtestClient runClientGameTest` verifies that the same entity ID disappears and returns in the client world.

## Profiling

To profile your workload, start the manual server and identify its JVM with `jcmd -l`. From a writable directory, record one minute with Java Flight Recorder:

```shell
jcmd <server-pid> JFR.start name=vistack settings=profile duration=60s filename=vistack.jfr
```

Repeat the same player movement and entity counts in two runs, first with no hide requests and then with the expected hide/show workload. Compare server-thread CPU samples and allocation samples in JDK Mission Control. The regression suite checks ownership across 48 viewers and 512 target UUIDs. CPU, allocation rate, and tick latency have no published benchmark.

## Compatibility

On Minecraft 26.4.1, all four server GameTests passed with Fabric Loader 0.20.1 and Fabric API 0.170.1+26.4.1.

On Minecraft 26.4, all four server GameTests passed on Fabric Loader 0.20.1 with Fabric API 0.169.3+26.4 and with each of the following mods installed individually:

| Mod | Tested Fabric build |
| --- | --- |
| Lithium | 0.27.0+mc26.4 |
| C2ME | 0.4.2-alpha.0.159+26.4 |
| ServerCore | 1.6.0+26.4 |
| Polymer | 0.19.0+26.4-rc-1 (tested on final 26.4) |
| Moonrise | 1.3.0-beta.1+78ac3f2 |

The tests check visibility against the server's chunk delivery state. Moonrise maintains its own sent set, so marking a chunk pending in the vanilla sender does not make it unsent in Moonrise. A separate first-entry test exercises show before actual chunk delivery. The client toggle test passed against a dedicated server without optimization mods.

VMP and VMP with Lithium were skipped because no 26.4 Fabric build was found. BetterModel's 26.4 branch compiled at commit `ba0d5f96adc4528dfeab882f2060618c1effc98a`, but its command initialization failed on the missing Minecraft class `SharedSuggestionProvider` before GameTests could start.

[MIT License](LICENSE)
