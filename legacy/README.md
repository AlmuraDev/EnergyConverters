# Energy Converters 1.12.2 sources

`1.12.2/` is the Energy Converters 1.3.7 tree (Minecraft 1.12.2, Forge 14.23.5) as it was on `mc_1.12` when the 26.3 port
started. It is not compiled. The 26.3 code under `src/main` is written fresh on NeoForge 26.3.

## What changed in the port

- EU (IC2) and FE are one energy system on 26.3: NeoForge's energy (`Capabilities.Energy.BLOCK`), which Tech Reborn's
  machines and cables use. The EU converters keep their 1.12 ids and `tier` property (`lv`, `mv`, `hv`, `ev`, `iv`) and now
  move NeoForge energy at Tech Reborn's (and IC2's) rates: 32, 128, 512, 2048 and 8192 a tick.
- 1.12's FE, RF and Tesla converters (`energy_consumer_fe`, `energy_producer_fe`, `_rf`, `_tesla`) are gone; the EU converters
  take their place. Worlds converted from 1.12 map them onto the EU converters.
- MJ uses BuildCraft 26.3's `buildcraft.api.mj` (NeoForge block capabilities). It is optional: the MJ blocks are always
  registered and only move power while BuildCraft is installed. `libs/` holds BuildCraft's MJ API classes, compile only.
- Config: `config/energyconverters.toml` (NeoForge) instead of 1.12's Forge config. `euConversionFactor`, `rfConversionFactor`
  and `teslaConversionFactor` are gone; `energyBridgeBuffer`, `feConversionFactor` (used by the EU converters),
  `mjConversionFactor`, `conversionLoss` and `showInfoTooltips` keep their 1.12 names and defaults.
- EU producers no longer keep an internal buffer (1.12 `buffer`): they take from the bridge as they give out, so nothing is
  saved but the bridge's `energy`.
- Recipes use Tech Reborn's parts in place of IC2's (cable of the tier, transformer, basic machine frame, electronic circuit);
  without Tech Reborn the LV producer takes 1.12's FE producer recipe. The MJ recipe uses BuildCraft 26.3's wooden pipe,
  stirling engine and iron gears.
