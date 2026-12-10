# #0002 Moonrise Fabric 1.2.3+67ddf0d passes ordinary chunk entry but the synthetic ready-view pairing assertion fails on tick 0. Real-client pending-chunk behavior is unverified.

- 2026-12-09T14:07:00Z `issue`: Moonrise Fabric 1.2.3+67ddf0d passes ordinary chunk entry but the synthetic ready-view pairing assertion fails on tick 0. Real-client pending-chunk behavior is unverified. [src/gametest/java/io/github/toxicity188/entityvisibility/VisibilityGameTest.java]
- 2026-12-09T14:17:29Z `attempt`: Waiting for actual initial pairing fixed the tick-0 fixture. Moonrise 1.2.3 delegates isChunkTracked to RegionizedPlayerChunkLoader.isChunkSent; the vanilla sender pending fixture fails on tick 223. Ordinary entry and player lifecycle tests pass. (partial)
