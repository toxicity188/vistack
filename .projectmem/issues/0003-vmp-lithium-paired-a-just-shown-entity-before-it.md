# #0003 VMP + Lithium paired a just-shown entity before its pending chunk was sent when updatePlayer ran again at tick 220.

- 2026-12-09T14:12:10Z `issue`: VMP + Lithium paired a just-shown entity before its pending chunk was sent when updatePlayer ran again at tick 220.
- 2026-12-09T14:13:52Z `attempt`: The tracking predicate now also checks the viewer's pending chunk and UUID. Public canSee continues to reflect only hide ownership. (worked)
- 2026-12-09T14:13:59Z `fix`: VMP + Lithium, VMP with staging and VMP without staging passed all four GameTests, including an explicit pre-send updatePlayer and post-send pairing.
