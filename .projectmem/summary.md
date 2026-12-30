# projectmem - vistack

_Last updated: 2026-12-10_

## Project purpose
Minecraft 26.3 전용 Fabric 서버 라이브러리다. 서버 모드가 특정 플레이어에게 실제 엔티티를 숨길 때 사용한다. Java 25, Fabric Loader 0.20.1, Loom 1.19.7, Gradle Wrapper 9.9.3으로 검증했다. Mojang 이름을 그대로 사용한다. Fabric API는 서버…

## Recent issues
- [OPEN] #0002 Moonrise Fabric 1.2.3+67ddf0d passes ordinary chunk entry but the synthetic ready-view pairing assertion fails on tick 0. Real-client pending-chunk behavior is unverified. [src/gametest/java/io/github/toxicity188/entityvisibility/VisibilityGameTest.java] (open)
  - Partial attempt: Waiting for actual initial pairing fixed the tick-0 fixture. Moonrise 1.2.3 delegates isChunkTracked to RegionizedPlayerChunkLoader.isChunkSent; the vanilla sender pending fixture fails on tick 223. Ordinary entry and player lifecycle tests pass.
- [DONE] #0003 VMP + Lithium paired a just-shown entity before its pending chunk was sent when updatePlayer ran again at tick 220. (fixed)
- [DONE] #0001 A last show while the chunk was pending left a stationary target unpaired on Fabric and VMP at tick 240. [src/gametest/java/io/github/toxicity188/entityvisibility/VisibilityGameTest.java] (fixed)

## Decisions
- No decisions logged yet.

## Notes
- Manual test uses runManualServer on 127.0.0.1:25566. Grant op to the connected offline profile with op @a[name=Player0,limit=1]. -PtestClient runClientGameTest verified ArmorStand removal and restoration in the actual client world.
- IntelliJ inspections covered 16 Java and 2 Gradle Kotlin files. Minecraft owns entity level references; the 26.3 GameTest connection fixture requires the deprecated registered mock player helper. Loom runs use sourceSet, runDirectory and programArguments.
- New feature: feat: update to 26.4 [src/gametest/java/io/github/toxicity188/entityvisibility/VisibilityClientTest.java]

## Key files
- `PlayerChunkSender.sendChunk`
- `0.20.1`
- `beta.7.238`
- `1.2.3`
- `RegionizedPlayerChunkLoader.isChunkSent`
- `127.0.0.1:25566`
- `26.3`
- `src/gametest/java/io/github/toxicity188/entityvisibility/VisibilityClientTest.java`
- `AGENTS.md`
- `README.md`
- `build.gradle.kts`
- `src/gametest/java/io/github/toxicity188/entityvisibility/VisibilityCommands.java`
- `src/gametest/java/io/github/toxicity188/entityvisibility/VisibilityGameTest.java`
- `26.4`

## Open questions
- None logged yet.
