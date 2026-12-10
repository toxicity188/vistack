# #0001 A last show while the chunk was pending left a stationary target unpaired on Fabric and VMP at tick 240.

- 2026-12-09T13:52:39Z `issue`: A last show while the chunk was pending left a stationary target unpaired on Fabric and VMP at tick 240. [src/gametest/java/io/github/toxicity188/entityvisibility/VisibilityGameTest.java]
- 2026-12-09T13:52:42Z `attempt`: Queued the target UUID on the viewer for the pending chunk and re-evaluated on PlayerChunkSender.sendChunk return. (worked)
- 2026-12-09T13:52:49Z `fix`: Fabric 0.20.1 and VMP beta.7.238 GameTest passed stationary post-send pairing at tick 240.
