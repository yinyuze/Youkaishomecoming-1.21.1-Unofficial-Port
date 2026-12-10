## 4.1.50
### New Features
- **Touhou Little Maid Integration**: Maids can now use Youkai's Homecoming spell cards and danmaku to attack hostile mobs without consuming them. Select the "Danmaku" task in the maid's task panel. Spell cards are prioritized over regular danmaku.
### Technical
- Updated DanmakuAPI to 3.0.5+2 (changed `ItemSpell.tick(Player)` → `tick(LivingEntity)` to allow non-player entities to cast spell cards).
- Server-side verified: runs without issues on dedicated NeoForge 1.21.1 server.

## 4.1.51
### Bug Fixes
- **Fixed /fly compatibility**: Fixed Youkai's Homecoming revoking flight granted by other mods (FTB Essentials `/fly`, etc.). The mod now only revokes flight that it granted itself (via Reimu's Hairband or Cirno's Wings + Fairy effect).

## 4.1.52
### New Features
- Ported boss Remilia Scarlet from 1.20.1, added her summoning method and spell card drop.
- Improved Touhou Little Maid combat flexibility — maids can now rotate through multiple spell cards during danmaku battles.
- Increased spell card "Dream Nature" damage (doubled).
- Donation Box now grants +5 reputation per Gold Ingot/Emerald donated.
- Player hatred is cleared on death, respawn, or switching to Creative/Spectator mode.
### Bug Fixes
- Fixed abnormal Reimu hostility caused by character reputation issues.
- Fixed laser damage calculation bug that could one-shot the Ender Dragon.
- Fixed all Touhou characters incorrectly having the feeding interaction.
### Technical
- Updated DanmakuAPI to 3.0.5+3.
- Removed stale danmaku_api jars from compile classpath.

## 4.1.53
### New Features
- Maid danmaku/spell card damage now scales with favorability level — multiplier ×1/×2/×4 for levels 1/2/3, plus the maid's base attack damage added on top (formula: base × multiplier + attack).
### Bug Fixes
- Fixed Ancient City loot chests being emptied by this mod (a missing udumbara_chest_loot loot table caused l2core to throw an exception, wiping the entire chest contents).
- Fixed Reimu's Hairband granting permanent creative flight that wasn't revoked after unequipping.

## 4.2.0
### New Features
- Added crafting recipes for sake bottles and bottled drink items (Red Wine, White Wine, Burgundy, Champagne, Van Allen).
- Added placement functionality for bottled drink items.
- Bottled soy sauce and bottled mayonnaise are now compatible with Cuisine Board and Cooking Pot recipes.
- Added crafting recipes for Sauce Rack, Ingredient Rack, and Wine Shelf.
- Ported basket items from 1.20.1 (e.g. Basket of Apples, Basket of Carrots).
- Ported spell card from 1.20.1: Hell Sign "Star and Stripe" (currently only obtainable in Creative Mode).
### Bug Fixes
- Fixed rendering errors and missing storage functionality for Sauce Rack, Ingredient Rack, and Wine Shelf.
- Fixed Drunk effect not causing screen shake/wobble.
- Fixed missing soy sauce/mayonnaise rendering on Cuisine Board.
- Fixed Cooking Pot incorrectly handling soy sauce/cream (item form input → soup base).
- Fixed incomplete usage mechanics for bottled drink items.

## 4.2.1
### New Features
- Added soft compatibility with Thirst Was Taken: coffees, teas, sakes, wines, juices, popsicles and various soup bowls now restore thirst when consumed.
### Bug Fixes
- Fixed danmaku desync and stutter caused by EntityCulling incorrectly culling danmaku entities.

## 4.2.2
### New Features
- Ported grape vine system from 1.20.1: shearing mature grapes now converts them into vine trunks that grow into a full vine structure (trunk/vines/branches/fruits).
- Expanded tea tree to 8 growth stages with tiered harvest: stage 6 yields tea leaves, stage 7 yields camellia flowers, stage 8 yields tea seeds.
- Added camellia item as tea tree intermediate harvest product.
- Tea tree now grows 4x slower after reaching double-block stage.
- Ported custom plant models for tea bush and grape vine rendering from 1.20.1.
### Bug Fixes
- Fixed Reimu's hairband flight ability incorrectly activating when wearing any hat in curios slot.
- Fixed Koishi's hat cooldown not applying when worn in curios slot.
- Fixed Rumia not entering EX state due to missing damage cap in non-EX form.
- Fixed Rumia's hairband drop condition (now only requires danmaku kill, no longer requires player entity check).
- Fixed grape vine growth speed being near-zero (was checking soil at wrong position).
- Fixed "Kappa Village" advancement being unobtainable due to commented-out trigger.
- Fixed crash when interacting with vine blocks (ModSounds reference updated for 1.21.1).

## 4.2.3
### Bug Fixes
- Fixed non-vanilla dye color danmaku (from mods like Delicate Dyes/Arts and Crafts) rendering as purple-black blocks when fired as projectiles.

## 4.2.4
### New Features
- Ported the danmaku battle (Spell Card Rules) system from 1.20.1: grazing builds power, and getting hit consumes bombs/lives with invulnerability frames instead of dealing direct damage, restoring the proper Spell Card duel experience.
- Added a power/lives/bombs HUD with a blinking invulnerability countdown, so players unfamiliar with Touhou mechanics can tell when they are temporarily safe and unable to fire.
- Made rice, cooked rice, and related cooking-pot recipe ingredients cross-mod compatible (e.g. with Kaleidoscope Cookery), so recipes now accept equivalent items from other mods.

## 4.2.5
### New Features
- Adjusted the "Satisfied Reimu" advancement from 142 to 116 items, removing raw ingredients and basic semi-processed foods (raw fish, raw meat, raw vegetables, etc.) to align with the original 1.20.1 version's advancement design.
### Bug Fixes
- Fixed Reimu showing heart particles on every food item regardless of repetition or advancement relevance: hearts now only appear when feeding advancement-required foods for the first time.
- Fixed the natto recipe failing to load due to incorrect ItemStack serialization format in the fermentation recipe JSON.

## 4.2.6
### Bug Fixes
- Fixed a server-crashing infinite loop in FastProjectileAPI's collision detection: `IEntityCache.foreach()` could enter an unbounded triple loop when a projectile had abnormal velocity, causing the server to hang indefinitely. Added section traversal bounds to cap iteration at a safe maximum.
- Fixed abnormal projectile velocity causing runaway chunk scanning: `BaseProjectile` now validates velocity each tick, clamping `NaN`, `Infinity`, or vectors exceeding 100 blocks/tick to zero before computing collision.
- Fixed progressive danmaku lag that worsened over time: bullets were performing collision checks against every other bullet in the same area, creating O(n²) scaling. Bullets now skip collision with other projectile entities since bullet-to-bullet hits have no gameplay effect. This eliminates the quadratic slowdown without reducing bullet count or visual density.

## 4.2.7

### New Features
- Added Civillis compatibility: Touhou characters are no longer affected by civilization flee mechanics or spawn suppression. Implemented via NeoForge event listener (removes injected flee goals) and Civillis datapack whitelist (bypasses spawn gate).
- Added Curios rendering support: hats and hairbands equipped in Curios head slot now render on the player model (previously only rendered in the armor helmet slot).

### Bug Fixes
- Fixed Udumbara crop missing its age-6 harvest mechanic: right-clicking at ~80% growth now drops seeds, resets to age 2, and triggers the "udumbara_leaves" advancement (matching 1.20.1 behavior).
- Fixed 6 bamboo bowl food items (tutu congee, rice powder pork, kaguya hime and their raw variants) rendering as purple-black blocks when placed. Missing parent model files were restored.
- Fixed tarte_lune and red_velvet rendering as purple-black blocks: updated model parent paths from `farmersdelight:block/pie` to `farmersdelight:block/template_pie` (renamed in Farmer's Delight 1.21).
- Removed invalid stonecutting recipe: iron ingot → short iron pot.
- Removed conflicting moka pot recipe: coffee powder → americano (conflicted with espresso recipe). The espresso → americano recipe remains.
- Fixed red_velvet block Chinese translation from "红色天鹅绒色" to "红丝绒蛋糕".

### Technical
- Optimized FastProjectileAPI collision detection (previously consuming ~45% of server tick time, now expected ~5-10%):
  - Added distance-squared pre-check in `IEntityCache.foreach()` to skip entities far from the search box before running expensive AABB intersection tests
  - Eliminated redundant `partEntities` traversal: previously duplicated across all 27 sections per search, now processed once at the end
  - Merged hit/graze sampling passes: players that miss the hit box now only require 1 sample pass instead of 2
  - Reused `EntityStorageCache` objects via `reset()` instead of allocating new instances each tick, reducing GC pressure
  - Split graze search area: graze checks now iterate `ServerLevel.players()` directly (typically 1-4 players) instead of inflating the broad-phase search region

## 4.2.8

### New Features
- Added Camellia accessory support: can be worn in the Curios head slot and renders on the player model. While worn, prevents Phantom from spawning on the wearer.

### Bug Fixes
- Fixed Sober effect failing to properly clear Youkaified (妖怪化) and Youkaifying (半妖怪化) states.
- Fixed Diversity compatibility: crops now correctly trigger their associated advancements when harvested through Diversity's right-click harvest feature.
- Fixed two-tall coffea/tea crops being corrupted when right-click-harvested in multi-mod environments (Quark / FTB Ultimine): right-clicking either half now correctly drops fruit and resets growth without orphaning the upper half or wiping the crop.
- Fixed Flesh Chocolate Mousse , Red Velvet Cake and Scarlet Devil Cake recipes: now correctly require Blood Bottle instead of an empty Glass Bottle, matching the 1.20.1 recipes. Milk inputs now accept any milk item (milk bucket / Farmer's Delight milk bottle) via the `c:foods/milk` tag.


## 4.2.9

### New Features
- Added configurable attribute modifiers for the Youkaified effect: max health bonus (default +20 flat), attack damage bonus (default +50% on base), and movement speed bonus (default +30% on total). All values update live without restarting the game.
- Added configurable attribute modifiers for the Fairy effect: max health, attack damage, movement speed, plus a new danmaku hitbox modifier (default -50%, makes the player harder to hit by danmaku while in the Fairy state). All values update live.
- Added a master switch for Curios slot support on this mod's hats, hairbands and accessories. When disabled, accessories are recognized only in vanilla equipment slots even if Curios is loaded.
- Added a configurable cooldown for the Koishi hat: how long the hat's continuous unconscious effect stays suppressed after being interrupted by an attack or opening a container (default 200 ticks; set to 0 to disable interruption).
- Backported missing configuration options from the 1.20.1 build and connected them to existing implementations: `exRumiaConversion`, `reimuSummonKill`, `reimuSummonMoney`, `reimuSummonCost`, `reimuHairbandFlightEnable`. These options now actually take effect.
- Reorganized server config groups: split the misplaced `rumiaHairbandDrop` out of the `reimu` group into its own `rumia` group, added a new `effect_modifiers` group for the new attribute options, and added a `compat` group for the Curios master switch.
- Added per-mob natural spawn toggles for Deer, Boar, Tuna, Crab and Lamprey under a new `natural_spawn` config group. Disabling a toggle prevents only NATURAL / CHUNK_GENERATION / SPAWNER spawns; spawn eggs, commands and breeding still work.
- Filled in Chinese translations for all configuration option titles and tooltips that were previously untranslated.

### Bug Fixes
- Fixed the "The Best Bunch" advancement not being triggered when harvesting grapes.


## 4.2.10

### New Features
- Added spawn rate multipliers for Deer, Boar, Tuna and Lamprey under the `natural_spawn` config group (0.0 blocks all, 1.0 keeps every attempt), letting server owners fine-tune density without hard-disabling a species. Chinese translations included.

### Bug Fixes
- Fixed server crash when a chunk containing Marisa unloaded.
- Fixed bamboo-based foods (raw bamboo, rice powder pork, kaguya hime, tutu congee, etc.) rendering misaligned when placed inside a steamer.

### Balance
- Reduced natural spawn density for Deer and Boar.
  - Boar: weight `20 → 10`, group size `2-3 → 1-2`; biomes trimmed to `#is_forest + #is_taiga + youkai_biomes`.
  - Deer: weight `14 → 10`, group size `2-3 → 1-2`; biomes trimmed to `#is_forest + meadow + cherry_grove + youkai_biomes`.
  - Tuna and Lamprey unchanged; use the new spawn rate config to reduce them further.

### QoL
- Ingredient rack now prefers the main inventory over the hotbar when retrieving items with an empty main hand. Shift-click for a full stack still works.


## 4.2.11

### New Features
- Added Create Mechanical Harvester compatibility: the harvester can now properly harvest tea trees and grape vine crops without destroying them.
  - Tea tree: harvestable at 75% growth (age ≥ 6), drops tea leaves, resets to age 4 (single-block bush state).
  - Grape vine structure (center vine, branch vine, hanging fruit): harvestable at max age, drops grapes, resets to base age. Harvested items are sent into contraption storage.
  - Immature crops are ignored by the harvester and left intact.
  - Create is an optional dependency; the mod functions normally without it installed.


## 4.2.12

### New Features
- Backported three flesh entries from 1.20.1: `flesh_feast` (block), `raw_flesh_feast` (item) and `bloody_flesh` (saucer dish). Names, tooltips and Reimu-response tag behavior all follow the existing weird-meat/flesh switching.
- Added the "Source" tooltip to raw flesh: while wearing a Touhou hat, hovering shows the acquisition hint (kill human mobs with knife while youkaifying/youkaified); otherwise shows `???`.
- `monstrosity` advancement icon now points at the `flesh_feast` block (matching 1.20.1).
- The bowl-of-flesh-feast cooking pot recipe is removed; the meal is now obtained by right-clicking the `flesh_feast` block.

### Bug Fixes
- Fixed save corruption when attacking Reimu with the "Dream World" spell card while Touhou Little Maid is not installed. `PlayerHolderMixin` now skips itself when the maid mod is absent instead of crashing during class transform.
- Fixed intermittent Windows 10 startup failures (~60% chance) caused by a class-loading race between the mod's TLM compat class and Touhou Little Maid's own worker thread. TLM compat registration is now deferred to `FMLCommonSetupEvent` and no longer touches TLM classes from `modloading-worker`.





## 4.2.13

### New Features
- Ported the full 1.20.1 kettle interaction: 1000 mB fluid tank + heat counter, no GUI. Empty-hand left click packs the kettle (items/fluid/heat) into an item; shift + right click dumps items; right click toggles handle/tray support; water bucket/bottle fills the tank; drink items go into recipe slots; other fluid containers route through `FluidItemTile`.
- Added 11 hand-written kettle recipe JSONs (BLACK/GREEN/WHITE/OOLONG_TEA, CORNFLOWER_TEA, GREEN_WATER, TEA_MOCHA, SAIDI_TEA, SAKURA_HONEY_TEA, GENMAI_TEA, SCARLET_TEA).
- Kettle hover tooltip shows `Heating: X%` / `Brewing: X%`.
- JEI kettle category now shows the tea bottle item as the output instead of a raw fluid.
- Restored the boil sound and bubble/steam particles that heated kettles emit.


### Bug Fixes
- Fixed client crash when REI is installed and any kettle/moka GUI is open. `BasePotMenu` no longer extends `RecipeBookMenu`, so REI's `DefaultRecipeBookExclusionZones` stops probing an unregistered `RecipeBookType` and no longer NPEs during render. The recipe-book side of the pot GUI was unused anyway (JEI/REI/EMI replace it).


## 4.2.13+1

- Added the missing kettle crafting recipe.
- Fixed the short iron pot crafting recipe.


## 4.2.14

### New Features
- Added stairs + stairs composition: right-clicking a stair with another material's stair in hand now produces a combined stair. The extra half returns to the player as a vertical slab of the second material.
- Added `disableCompositeBlocks` client config: hides the Composite Blocks creative tab entries from creative inventory and JEI. Placed blocks and right-click assembly are unaffected. Requires a game restart to take effect.
- Added `disableComposeMechanic` server config: disables the right-click compose mechanic entirely. Existing composite blocks are unaffected.

### Bug Fixes
- Fixed the compose mechanic being silently broken since porting: `CombinedBlockSet.init()` was never called, so the block-to-set lookup table was empty and no right-click composition worked.
- Fixed BIRCH wood type registering `BRICK_STAIRS` as its stair block (copy-paste typo), which prevented birch stairs from participating in any composition.
- Fixed hats, hairbands and Cirno wings leaking into the Composite Blocks creative tab. The default creative tab is now restored to the main mod tab after composite blocks are registered.
- Fixed Curios head/back slot definitions clobbering Curios defaults: added the missing `curios:tag` validator so that accessory tooltips correctly show the slot hint and third-party head-accessory mods keep working.
- Added a Curios can-equip fallback so this mod's hats/hairbands/wings can still be equipped even when another mod attaches a narrow validator to the head slot (e.g. GoetyDelight's doll-only rule).
- Fixed a misleading Curios query name (`hasWings` was used for head-slot checks); consolidated the query and cleaned up related slot-check logic.


## 4.2.15

### Bug Fixes
- Restored the missing Honey Glazed Cucumber food item, including its Cooking Pot recipe and vegetable-food classification.
- Fixed Cirno's Wings not granting flight while equipped in the Curios back slot with the Fairy effect active.


## 4.2.16

### Compatibility
- Updated the bundled Danmaku API to 3.0.5+7 and aligned it with Gensokyo Legacy, so both mods share one API and one set of danmaku items when installed together.
- Preserved Youkai's Homecoming's graze, power, hitbox, and danmaku restriction mechanics through compatibility hooks for the newer API.
- Restored EntityCulling compatibility: danmaku and lasers are once again excluded from its occlusion and tick culling, preventing visual desync and stutter.

### Bug Fixes
- Fixed the Steamer's status hints showing untranslated translation keys instead of the intended instructions.
- Restored the missing Youkai's Danmaku creative tab after the Danmaku API update and repopulated it with the shared API's danmaku items.
- Reorganized the creative inventory: accessories and spell cards now appear under Youkai's Danmaku, all spawn eggs appear under Youkai's Homecoming, and the current custom tab titles now have Simplified Chinese translations.

### Technical
- Preserved the earlier projectile safety and performance fixes after the API update: malformed projectile velocity is clamped to zero, and danmaku-to-danmaku collision is explicitly skipped to prevent quadratic collision cost.


## 4.2.17

### Configuration
- Added the `enableReputationMechanic` server config for the standalone legacy reputation system; it is disabled by default. While disabled, reputation no longer increases, decreases or decays, and characters treat players as strangers. Existing reputation data is preserved, and the reputation/dialogue system in Gensokyo Legacy is unaffected.

### Compatibility
- Fixed the source/flowing registration of drink and sake fluids, allowing Create fluid tanks and basins to correctly recognize and display their contents instead of appearing empty. Existing fluid registry IDs remain unchanged.
- Added soft-compatible Create filling and item-drain emptying recipes for every registered drink and condiment fluid: normal containers use 250 mB, while placeable large bottles use 1000 mB. Empty containers are returned correctly, and the recipes load only when Create is installed.
- Completed Civillis expulsion compatibility: all 12 Youkai's Homecoming characters are now placed on Civillis' flee-goal whitelist before goals are injected, with a fallback that removes both idle-flee and combat-panic goals when entities enter the world.

### Bug Fixes
- Synchronized Scarlet Tea with the 1.20.1 recipe: it is brewed in the kettle from two black tea leaves and two blood bottles over 100 ticks, producing 1000 mB. Removed the extra fermentation-tank recipe that did not exist in 1.20.1.


## 4.2.18

### Bug Fixes
- Restored the 1.20.1 Red Velvet Cake behavior. Eating the placed cake or a slice counts toward youkaification, seven slices reassemble a cake, and a whole cake yields seven slices on the cutting board.
- Fixed a crash when slicing finished sushi on the cuisine board with a Farmer's Delight knife.
- Restored Rumia's 1.20.1 nest-return behavior. Once she has a home, she follows short waypoints toward it from any distance while active. Returning uses the existing ground and flight navigation. Existing unbound Rumias can adopt the nearest loaded youkai nest within 128 blocks.
- Grouped accessories, character spell cards, custom spell cards, bullets, and lasers in the Youkai's Danmaku creative tab. Bullets and lasers are ordered by shape and dye color.

### Compatibility
- The maid's Danmaku Battle task uses Touhou Little Maid's Danmaku Attack description and search range. Maid bullets, lasers, and spell cards respect the maid's attack list and ignore lists. Explicitly hostile entries can be hit. When an owner damages a friendly or neutral mob, all of that owner's maids permanently learn to target its entity type, subject to the attack and ignore lists. The server option `maidDanmakuAttackListOnly` restricts damage to listed types and defaults to off.


## 4.2.19

### Bug Fixes
- Fixed a crash when right-clicking Red Velvet Cake with an item in hand while using Farmer's Delight 1.3.1.
- Restored the rotating spell circles that Touhou characters display in combat.
- Restored per-hit damage caps for Touhou characters. The `enableTouhouCharacterDamageCap` server setting is off by default.
- Fixed ingredient icons spilling outside the stockpot's on-screen hint box.
- Fixed an intermittent client startup crash when Youkai's Homecoming and Gensokyo Legacy initialize the shared projectile renderer.
- Fixed Curios compatibility so head and back slot definitions merge with other mods and data packs. Tagged accessories now respect Curios and other mods' equip restrictions.
