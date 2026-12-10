## 4.1.50
### New Features
### 新增功能
- **Touhou Little Maid Integration**: Maids can now use Youkai's Homecoming spell cards and danmaku to attack hostile mobs without consuming them. Select the "Danmaku" task in the maid's task panel. Spell cards are prioritized over regular danmaku.
- **车万女仆联动**：女仆现在可以使用妖怪归家的符卡和弹幕攻击敌对生物，且不会消耗它们。在女仆的任务面板中选择"弹幕攻击"任务。符卡优先于普通弹幕。
### Technical
### 技术优化
- Updated DanmakuAPI to 3.0.5+2 (changed `ItemSpell.tick(Player)` → `tick(LivingEntity)` to allow non-player entities to cast spell cards).
- 更新 DanmakuAPI 到 3.0.5+2（`ItemSpell.tick(Player)` → `tick(LivingEntity)`，允许非玩家实体施放符卡）。
- Server-side verified: runs without issues on dedicated NeoForge 1.21.1 server.
- 服务端验证：在专用 NeoForge 1.21.1 服务端上运行无异常。

## 4.1.51
### Bug Fixes
### 问题修复
- **Fixed /fly compatibility**: Fixed Youkai's Homecoming revoking flight granted by other mods (FTB Essentials `/fly`, etc.). The mod now only revokes flight that it granted itself (via Reimu's Hairband or Cirno's Wings + Fairy effect).
- **修复 /fly 兼容**：修复妖怪归家会撤销其他模组授予的飞行（FTB Essentials `/fly` 等）。本模组现在只撤销自己授予的飞行（灵梦的大蝴蝶结或琪露诺的翅膀 + 妖精化效果）。

## 4.1.52
### New Features
### 新增功能
- Ported boss Remilia Scarlet from 1.20.1, added her summoning method and spell card drop.
- 从 1.20.1 移植 Boss 蕾米莉亚·斯卡雷特，添加了其召唤方式和符卡掉落。
- Improved Touhou Little Maid combat flexibility — maids can now rotate through multiple spell cards during danmaku battles.
- 改进车万女仆战斗灵活性——女仆现在可以在弹幕战中轮换使用多张符卡。
- Increased spell card "Dream Nature" damage (doubled).
- 提升符卡「梦想天生」的伤害（翻倍）。
- Donation Box now grants +5 reputation per Gold Ingot/Emerald donated.
- 赛钱箱每投入一颗金锭/绿宝石现在会增加 +5 声望。
- Player hatred is cleared on death, respawn, or switching to Creative/Spectator mode.
- 玩家死亡、重生或切换到创造/旁观模式时，仇恨值会被清空。
### Bug Fixes
### 问题修复
- Fixed abnormal Reimu hostility caused by character reputation issues.
- 修复因角色声望问题导致的灵梦异常敌对。
- Fixed laser damage calculation bug that could one-shot the Ender Dragon.
- 修复激光伤害计算错误，此前可能一击秒杀末影龙。
- Fixed all Touhou characters incorrectly having the feeding interaction.
- 修复所有东方角色错误地拥有喂食交互的问题。
### Technical
### 技术优化
- Updated DanmakuAPI to 3.0.5+3.
- 更新 DanmakuAPI 到 3.0.5+3。
- Removed stale danmaku_api jars from compile classpath.
- 从编译类路径中移除过时的 danmaku_api jar。


## 4.1.53
### New Features
### 新增功能
- Maid danmaku/spell card damage now scales with favorability level — multiplier ×1/×2/×4 for levels 1/2/3, plus the maid's base attack damage added on top (formula: base × multiplier + attack).
- 女仆的弹幕/符卡伤害现在会随好感度等级缩放——1/2/3 级的倍率分别为 ×1/×2/×4，另外还叠加女仆的基础攻击力（公式：弹幕最终伤害=弹幕基础伤害×好感度倍率+女仆基础攻击力）。
### Bug Fixes
### 问题修复
- Fixed Ancient City loot chests being emptied by this mod (a missing udumbara_chest_loot loot table caused l2core to throw an exception, wiping the entire chest contents).
- 修复远古城市战利品箱被本模组清空的问题（缺失的 udumbara_chest_loot 战利品表让 l2core 抛异常，清空了整个箱子）。
- Fixed Reimu's Hairband granting permanent creative flight that wasn't revoked after unequipping.
- 修复灵梦的大蝴蝶结授予的创造飞行在卸下后没有被撤销的问题。

## 4.2.0
### New Features
### 新增功能
- Added crafting recipes for sake bottles and bottled drink items (Red Wine, White Wine, Burgundy, Champagne, Van Allen).
- 新增大瓶子和瓶装饮品（经典红葡萄酒、白桦森林半干白葡萄酒、勃艮第干红葡萄酒、香槟气泡甜白葡萄酒、范艾伦干红葡萄酒）的合成配方。
- Added placement functionality for bottled drink items.
- 新增瓶装饮品的放置功能。
- Bottled soy sauce and bottled mayonnaise are now compatible with Cuisine Board and Cooking Pot recipes.
- 瓶装酱油和瓶装蛋黄酱现在兼容料理台和大汤锅配方。
- Added crafting recipes for Sauce Rack, Ingredient Rack, and Wine Shelf.
- 新增调料架、原料架和酒柜的合成配方。
- Ported basket items from 1.20.1 (e.g. Basket of Apples, Basket of Carrots).
- 从 1.20.1 移植篮装物品（如篮装苹果、篮装胡萝卜等）。
- Ported spell card from 1.20.1: Hell Sign "Star and Stripe" (currently only obtainable in Creative Mode).
- 从 1.20.1 移植符卡：狱符「星星与条纹」（当前仅创造模式可获得）。
### Bug Fixes
### 问题修复
- Fixed rendering errors and missing storage functionality for Sauce Rack, Ingredient Rack, and Wine Shelf.
- 修复调料架、原料架和酒柜的渲染错误和缺失的存储功能。
- Fixed Drunk effect not causing screen shake/wobble.
- 修复醉酒效果不引起屏幕晃动的问题。
- Fixed missing soy sauce/mayonnaise rendering on Cuisine Board.
- 修复料理台上酱油/蛋黄酱不渲染的问题。
- Fixed Cooking Pot incorrectly handling soy sauce/cream (item form input → soup base).
- 修复大汤锅错误处理酱油/奶油（物品输入 → 汤底）的问题。
- Fixed incomplete usage mechanics for bottled drink items.
- 修复瓶装饮品使用机制不完整的问题。

## 4.2.1
### New Features
### 新增功能
- Added soft compatibility with Thirst Was Taken: coffees, teas, sakes, wines, juices, popsicles and various soup bowls now restore thirst when consumed.
- 新增对 Thirst Was Taken 的软兼容：咖啡、茶、清酒、葡萄酒、果汁、冰棍以及各类汤碗在食用时可以补充口渴度。
### Bug Fixes
### 问题修复
- Fixed danmaku desync and stutter caused by EntityCulling incorrectly culling danmaku entities.
- 修复 EntityCulling 错误剔除弹幕实体导致的弹幕不同步和卡顿。

## 4.2.2
### New Features
### 新增功能
- Ported grape vine system from 1.20.1: shearing mature grapes now converts them into vine trunks that grow into a full vine structure (trunk/vines/branches/fruits).
- 从 1.20.1 移植葡萄藤系统：对成熟葡萄使用剪刀现在会将其转为藤蔓主干，进而长成完整藤蔓结构（主干/藤蔓/分支/果实）。
- Expanded tea tree to 8 growth stages with tiered harvest: stage 6 yields tea leaves, stage 7 yields camellia flowers, stage 8 yields tea seeds.
- 茶树扩展为 8 个生长阶段并分级采收：阶段 6 产生茶叶，阶段 7 产生山茶花，阶段 8 产生茶籽。
- Added camellia item as tea tree intermediate harvest product.
- 新增山茶花物品作为茶树的中间采收产物。
- Tea tree now grows 4x slower after reaching double-block stage.
- 茶树在进入双方块阶段后成长速度慢 4 倍。
- Ported custom plant models for tea bush and grape vine rendering from 1.20.1.
- 从 1.20.1 移植茶树与葡萄藤的自定义植物模型渲染。
### Bug Fixes
### 问题修复
- Fixed Reimu's hairband flight ability incorrectly activating when wearing any hat in curios slot.
- 修复戴任何 curios 头部槽帽子时错误激活灵梦大蝴蝶结的飞行能力。
- Fixed Koishi's hat cooldown not applying when worn in curios slot.
- 修复帽子先生在 curios 槽装备时冷却不生效。
- Fixed Rumia not entering EX state due to missing damage cap in non-EX form.
- 修复露米娅因非 EX 形态缺失伤害上限而无法进入 EX 状态。
- Fixed Rumia's hairband drop condition (now only requires danmaku kill, no longer requires player entity check).
- 修复露米娅发带的掉落条件（现在仅要求弹幕击杀，不再要求玩家实体检查）。
- Fixed grape vine growth speed being near-zero (was checking soil at wrong position).
- 修复葡萄藤成长速度近零（因检查错误位置的土壤）。
- Fixed "Kappa Village" advancement being unobtainable due to commented-out trigger.
- 修复"河童之里"进度因触发条件被注释掉而无法达成。
- Fixed crash when interacting with vine blocks (ModSounds reference updated for 1.21.1).
- 修复与藤蔓方块交互时崩溃的问题（ModSounds 引用已更新到 1.21.1）。

## 4.2.3
### Bug Fixes
### 问题修复
- Fixed non-vanilla dye color danmaku (from mods like Delicate Dyes/Arts and Crafts) rendering as purple-black blocks when fired as projectiles.
- 修复由非原版染色染料（如 Delicate Dyes / Arts and Crafts）产生的弹幕作为投射物飞行时渲染为紫黑方块的问题。

## 4.2.4
### New Features
### 新增功能
- Ported the danmaku battle (Spell Card Rules) system from 1.20.1: grazing builds power, and getting hit consumes bombs/lives with invulnerability frames instead of dealing direct damage, restoring the proper Spell Card duel experience.
- 从 1.20.1 移植弹幕战斗（符卡规则）系统：擦弹积攒 Power，被弹幕击中消耗 Bomb/命并进入无敌帧而非直接扣血，还原了正确的符卡决斗体验。
- Added a power/lives/bombs HUD with a blinking invulnerability countdown, so players unfamiliar with Touhou mechanics can tell when they are temporarily safe and unable to fire.
- 新增 Power/命/Bomb HUD 与闪烁的无敌倒计时，让不熟悉东方玩法的玩家能看清何时暂时安全、何时不能发射。
- Made rice, cooked rice, and related cooking-pot recipe ingredients cross-mod compatible (e.g. with Kaleidoscope Cookery), so recipes now accept equivalent items from other mods.
- 使稻米、熟稻米以及相关大汤锅配方原料跨模组兼容（如 Kaleidoscope Cookery），配方现在接受其他模组的等价物品。

## 4.2.5
### New Features
### 新增功能
- Adjusted the "Satisfied Reimu" advancement from 142 to 116 items, removing raw ingredients and basic semi-processed foods (raw fish, raw meat, raw vegetables, etc.) to align with the original 1.20.1 version's advancement design.
- 调整"满足的灵梦"进度：从 142 项减到 116 项，移除生食原料和基础半加工食物（生鱼、生肉、生菜等），与原 1.20.1 版本的进度设计对齐。
### Bug Fixes
### 问题修复
- Fixed Reimu showing heart particles on every food item regardless of repetition or advancement relevance: hearts now only appear when feeding advancement-required foods for the first time.
- 修复灵梦对任何食物都出现爱心粒子的问题：现在只在首次投喂进度所需食物时才出现爱心。
- Fixed the natto recipe failing to load due to incorrect ItemStack serialization format in the fermentation recipe JSON.
- 修复纳豆配方因发酵配方 JSON 中 ItemStack 序列化格式错误而加载失败的问题。

## 4.2.6
### Bug Fixes
### 问题修复
- Fixed a server-crashing infinite loop in FastProjectileAPI's collision detection: `IEntityCache.foreach()` could enter an unbounded triple loop when a projectile had abnormal velocity, causing the server to hang indefinitely. Added section traversal bounds to cap iteration at a safe maximum.
- 修复 FastProjectileAPI 碰撞检测中导致服务端崩溃的死循环：`IEntityCache.foreach()` 在投射物速度异常时可能进入无界三重循环，导致服务端永久卡死。新增分区遍历上界，将迭代次数限制在安全范围。
- Fixed abnormal projectile velocity causing runaway chunk scanning: `BaseProjectile` now validates velocity each tick, clamping `NaN`, `Infinity`, or vectors exceeding 100 blocks/tick to zero before computing collision.
- 修复投射物速度异常导致失控区块扫描：`BaseProjectile` 现在每 tick 校验速度，将 `NaN`、`Infinity` 或超过 100 方块/tick 的向量在计算碰撞前钳制为零。
- Fixed progressive danmaku lag that worsened over time: bullets were performing collision checks against every other bullet in the same area, creating O(n²) scaling. Bullets now skip collision with other projectile entities since bullet-to-bullet hits have no gameplay effect. This eliminates the quadratic slowdown without reducing bullet count or visual density.
- 修复随时间恶化的渐进式弹幕卡顿：子弹本来会对同区域内每颗其他子弹做碰撞检测，形成 O(n²) 复杂度。子弹现在跳过与其他投射物实体的碰撞（弹与弹的碰撞在玩法上无意义）。这消除了二次型下降但不减少子弹数量与视觉密度。

## 4.2.7
### New Features
### 新增功能
- Added Civillis compatibility: Touhou characters are no longer affected by civilization flee mechanics or spawn suppression. Implemented via NeoForge event listener (removes injected flee goals) and Civillis datapack whitelist (bypasses spawn gate).
- 新增 Civillis 兼容：东方角色不再受模组文礼的逃跑机制和生成抑制影响。通过 NeoForge 事件监听（移除注入的逃跑目标）与 Civillis 数据包白名单（绕过生成限制）实现。
- Added Curios rendering support: hats and hairbands equipped in Curios head slot now render on the player model (previously only rendered in the armor helmet slot).
- 新增 Curios 渲染支持：装备在 Curios 头部槽位的帽子和发带现在会渲染在玩家模型上（此前仅在盔甲头盔槽位时渲染）。

### Bug Fixes
### 问题修复
- Fixed Udumbara crop missing its age-6 harvest mechanic: right-clicking at ~80% growth now drops seeds, resets to age 2, and triggers the "udumbara_leaves" advancement (matching 1.20.1 behavior).
- 修复幻昙花作物缺失 age-6 收获机制的问题：在约 80% 成长度右键现在会掉落种子、回到 age 2 并触发"扦插"进度（与 1.20.1 行为一致）。
- Fixed 6 bamboo bowl food items (tutu congee, rice powder pork, kaguya hime and their raw variants) rendering as purple-black blocks when placed. Missing parent model files were restored.
- 修复 6 个竹碗食物（筒粥、粉蒸肉、竹取物语及其生料版本）放置时渲染为紫黑方块的问题。恢复了缺失的父模型文件。
- Fixed tarte_lune and red_velvet rendering as purple-black blocks: updated model parent paths from `farmersdelight:block/pie` to `farmersdelight:block/template_pie` (renamed in Farmer's Delight 1.21).
- 修复月亮派和红丝绒蛋糕放置时渲染为紫黑方块的问题：模型 parent 路径从 `farmersdelight:block/pie` 更新为 `farmersdelight:block/template_pie`（在 Farmer's Delight 1.21 中被重命名）。
- Removed invalid stonecutting recipe: iron ingot → short iron pot.
- 移除无效的切石配方：铁锭 → 矮锅。
- Removed conflicting moka pot recipe: coffee powder → americano (conflicted with espresso recipe). The espresso → americano recipe remains.
- 移除冲突的摩卡壶配方：咖啡粉 → 美式（与意式浓缩配方冲突）。意式浓缩 → 美式配方保留。
- Fixed red_velvet block Chinese translation from "红色天鹅绒色" to "红丝绒蛋糕".
- 修复红丝绒方块的中文翻译：从"红色天鹅绒色"改为"红丝绒蛋糕"。

### Technical
### 技术优化
- Optimized FastProjectileAPI collision detection (previously consuming ~45% of server tick time, now expected ~5-10%):
- 优化 FastProjectileAPI 碰撞检测（此前约占用服务端 tick 时间 45%，现在预期 5-10%）：
  - Added distance-squared pre-check in `IEntityCache.foreach()` to skip entities far from the search box before running expensive AABB intersection tests
  - `IEntityCache.foreach()` 增加距离平方预检，先跳过远离搜索盒的实体再进行昂贵的 AABB 相交测试
  - Eliminated redundant `partEntities` traversal: previously duplicated across all 27 sections per search, now processed once at the end
  - 消除多余的 `partEntities` 遍历：此前每次搜索在 27 个分区里重复，现在改为最后统一处理一次
  - Merged hit/graze sampling passes: players that miss the hit box now only require 1 sample pass instead of 2
  - 合并 hit/graze 采样：未命中命中盒的玩家现在只需 1 次采样而非 2 次
  - Reused `EntityStorageCache` objects via `reset()` instead of allocating new instances each tick, reducing GC pressure
  - 通过 `reset()` 复用 `EntityStorageCache` 对象而非每 tick 新建，降低 GC 压力
  - Split graze search area: graze checks now iterate `ServerLevel.players()` directly (typically 1-4 players) instead of inflating the broad-phase search region
  - 拆分 graze 搜索区域：graze 检查现在直接遍历 `ServerLevel.players()`（通常 1-4 人）而非扩大广域搜索区域

## 4.2.8
### New Features
### 新增功能
- Added Camellia accessory support: can be worn in the Curios head slot and renders on the player model. While worn, prevents Phantom from spawning on the wearer.
- 新增山茶花饰品支持：可装备在 Curios 头部槽位并在玩家模型上渲染。装备时可阻止幻翼在佩戴者身上生成。

### Bug Fixes
### 问题修复
- Fixed Sober effect failing to properly clear Youkaified (妖怪化) and Youkaifying (半妖怪化) states.
- 修复清醒效果无法正确清除妖怪化和半妖怪化状态的问题。
- Fixed Diversity compatibility: crops now correctly trigger their associated advancements when harvested through Diversity's right-click harvest feature.
- 修复 Diversity 兼容问题：作物通过 Diversity 的右键收获功能采集时现在能正确触发对应的进度。
- Fixed two-tall coffea/tea crops being corrupted when right-click-harvested in multi-mod environments (Quark / FTB Ultimine): right-clicking either half now correctly drops fruit and resets growth without orphaning the upper half or wiping the crop.
- 修复咖啡树/茶树等双方块高作物在多模组环境（Quark / FTB Ultimine）下被右键收获时损坏的问题：右键任一半现在都会正确掉落果实并回到基础成长阶段，不再残留上半或抹除整株。
- Fixed Flesh Chocolate Mousse, Red Velvet Cake and Scarlet Devil Cake recipes: now correctly require Blood Bottle instead of an empty Glass Bottle, matching the 1.20.1 recipes. Milk inputs now accept any milk item (milk bucket / Farmer's Delight milk bottle) via the `c:foods/milk` tag.
- 修复肉巧克力慕斯、红丝绒蛋糕与猩红恶魔蛋糕的配方：现在正确要求瓶装血液而非空玻璃瓶，与 1.20.1 配方一致。牛奶原料现在通过 `c:foods/milk` 标签接受任意牛奶（奶桶 / Farmer's Delight 奶瓶）。


## 4.2.9
### New Features
### 新增功能
- Added configurable attribute modifiers for the Youkaified effect: max health bonus (default +20 flat), attack damage bonus (default +50% on base), and movement speed bonus (default +30% on total). All values update live without restarting the game.
- 新增妖怪化效果的可配置属性修饰：最大生命加成（默认 +20 定值）、攻击伤害加成（默认基础 +50%）、移动速度加成（默认总量 +30%）。所有数值可实时生效，无需重启游戏。
- Added configurable attribute modifiers for the Fairy effect: max health, attack damage, movement speed, plus a new danmaku hitbox modifier (default -50%, makes the player harder to hit by danmaku while in the Fairy state). All values update live.
- 新增妖精化效果的可配置属性修饰：最大生命、攻击伤害、移动速度，以及新的弹幕命中盒修饰（默认 -50%，妖精化状态下更难被弹幕击中）。所有数值实时生效。
- Added a master switch for Curios slot support on this mod's hats, hairbands and accessories. When disabled, accessories are recognized only in vanilla equipment slots even if Curios is loaded.
- 新增本模组帽子、发带与饰品的 Curios 槽位支持总开关。禁用后即使装了 Curios，饰品也只在原版装备槽被识别。
- Added a configurable cooldown for the Koishi hat: how long the hat's continuous unconscious effect stays suppressed after being interrupted by an attack or opening a container (default 200 ticks; set to 0 to disable interruption).
- 新增帽子先生（恋恋帽子）可配置冷却：帽子的持续昏迷效果被攻击或打开容器打断后，恢复前的冷却时长（默认 200 tick；设为 0 可禁用打断）。
- Backported missing configuration options from the 1.20.1 build and connected them to existing implementations: `exRumiaConversion`, `reimuSummonKill`, `reimuSummonMoney`, `reimuSummonCost`, `reimuHairbandFlightEnable`. These options now actually take effect.
- 从 1.20.1 版本回移了缺失的配置项并接入现有实现：`exRumiaConversion`、`reimuSummonKill`、`reimuSummonMoney`、`reimuSummonCost`、`reimuHairbandFlightEnable`。这些选项现在真正生效。
- Reorganized server config groups: split the misplaced `rumiaHairbandDrop` out of the `reimu` group into its own `rumia` group, added a new `effect_modifiers` group for the new attribute options, and added a `compat` group for the Curios master switch.
- 重组服务端配置分组：将放错位置的 `rumiaHairbandDrop` 从 `reimu` 组拆出到新的 `rumia` 组；新增 `effect_modifiers` 组承载新的属性配置；新增 `compat` 组承载 Curios 总开关。
- Added per-mob natural spawn toggles for Deer, Boar, Tuna, Crab and Lamprey under a new `natural_spawn` config group. Disabling a toggle prevents only NATURAL / CHUNK_GENERATION / SPAWNER spawns; spawn eggs, commands and breeding still work.
- 新增鹿、野猪、金枪鱼、螃蟹和八目鳗的独立自然生成开关，位于新的 `natural_spawn` 配置分组下。关闭某项只会阻止 NATURAL / CHUNK_GENERATION / SPAWNER 生成；刷怪蛋、指令与繁殖仍然可用。
- Filled in Chinese translations for all configuration option titles and tooltips that were previously untranslated.
- 补充所有此前未翻译的配置项标题与提示的中文翻译。

### Bug Fixes
### 问题修复
- Fixed the "The Best Bunch" advancement not being triggered when harvesting grapes.
- 修复采摘葡萄不触发"苦后甘来"进度的问题。


## 4.2.10
### New Features
### 新增功能
- Added spawn rate multipliers for Deer, Boar, Tuna and Lamprey under the `natural_spawn` config group (0.0 blocks all, 1.0 keeps every attempt), letting server owners fine-tune density without hard-disabling a species. Chinese translations included.
- 在 `natural_spawn` 配置分组下新增鹿、野猪、金枪鱼、八目鳗的生成率倍数（0.0 全部阻止、1.0 保留所有尝试），让服主可以微调密度而不必彻底禁用某种。已包含中文翻译。

### Bug Fixes
### 问题修复
- Fixed server crash when a chunk containing Marisa unloaded.
- 修复包含雾雨魔理沙的区块卸载时服务端崩溃的问题。
- Fixed bamboo-based foods (raw bamboo, rice powder pork, kaguya hime, tutu congee, etc.) rendering misaligned when placed inside a steamer.
- 修复竹类食物（生竹、粉蒸肉、竹取物语、筒粥等）放入蒸笼后渲染位置错乱的问题。

### Balance
### 平衡
- Reduced natural spawn density for Deer and Boar.
- 降低鹿与野猪的自然生成密度。
  - Boar: weight `20 → 10`, group size `2-3 → 1-2`; biomes trimmed to `#is_forest + #is_taiga + youkai_biomes`.
  - 野猪：权重 `20 → 10`，群体大小 `2-3 → 1-2`；生物群系收窄至 `#is_forest + #is_taiga + youkai_biomes`。
  - Deer: weight `14 → 10`, group size `2-3 → 1-2`; biomes trimmed to `#is_forest + meadow + cherry_grove + youkai_biomes`.
  - 鹿：权重 `14 → 10`，群体大小 `2-3 → 1-2`；生物群系收窄至 `#is_forest + meadow + cherry_grove + youkai_biomes`。
  - Tuna and Lamprey unchanged; use the new spawn rate config to reduce them further.
  - 金枪鱼与八目鳗未变；如需进一步减少，使用新的生成率配置。

### QoL
### 体验改进
- Ingredient rack now prefers the main inventory over the hotbar when retrieving items with an empty main hand. Shift-click for a full stack still works.
- 原料架在使用者主手空手取物时现在优先从主背包取，而非快捷栏。潜行右键仍可整组取出。


## 4.2.11
### New Features
### 新增功能
- Added Create Mechanical Harvester compatibility: the harvester can now properly harvest tea trees and grape vine crops without destroying them.
- 新增机械动力"机械收割机"兼容：收割机现在能正确采集茶树与葡萄藤而不破坏它们。
  - Tea tree: harvestable at 75% growth (age ≥ 6), drops tea leaves, resets to age 4 (single-block bush state).
  - 茶树：在 75% 成长度（age ≥ 6）可被采集，掉落茶叶，回到 age 4（单方块灌木状态）。
  - Grape vine structure (center vine, branch vine, hanging fruit): harvestable at max age, drops grapes, resets to base age. Harvested items are sent into contraption storage.
  - 葡萄藤结构（中心藤、分支藤、悬挂果实）：最大成熟度时可被采集，掉落葡萄，回到基础年龄。采集物送入组装机存储。
  - Immature crops are ignored by the harvester and left intact.
  - 未成熟作物会被收割机忽略并保留。
  - Create is an optional dependency; the mod functions normally without it installed.
  - 机械动力是可选依赖；未安装时本模组功能正常。


## 4.2.12
### New Features
### 新增功能
- Backported three flesh entries from 1.20.1: `flesh_feast` (block), `raw_flesh_feast` (item) and `bloody_flesh` (saucer dish). Names, tooltips and Reimu-response tag behavior all follow the existing weird-meat/flesh switching.
- 从 1.20.1 回移了三项肉类内容：`flesh_feast`（怪肉宴，方块）、`raw_flesh_feast`（生怪肉宴，物品）与 `bloody_flesh`（怪肉刺身，碟装菜）。名称、提示文字及灵梦响应标签行为均沿用既有的怪肉/血肉切换逻辑。
- Added the "Source" tooltip to raw flesh: while wearing a Touhou hat, hovering shows the acquisition hint (kill human mobs with knife while youkaifying/youkaified); otherwise shows `???`.
- 怪肉新增"来源"提示：佩戴东方帽子时悬停显示获得提示（在妖怪化 / 半妖怪化状态下用刀击杀人类怪物）；否则显示 `???`。
- `monstrosity` advancement icon now points at the `flesh_feast` block (matching 1.20.1).
- "汉尼拔"进度图标改为指向 `flesh_feast`（肉宴）方块（与 1.20.1 一致）。
- The bowl-of-flesh-feast cooking pot recipe is removed; the meal is now obtained by right-clicking the `flesh_feast` block.
- 移除"碗装怪肉宴"的厨锅配方；现在通过右键 `flesh_feast`（肉宴）方块获取。

### Bug Fixes
### 问题修复
- Fixed save corruption when attacking Reimu with the "Dream World" spell card while Touhou Little Maid is not installed. `PlayerHolderMixin` now skips itself when the maid mod is absent instead of crashing during class transform.
- 修复未安装车万女仆时使用符卡「梦想天生」攻击灵梦导致存档损坏的问题。`PlayerHolderMixin` 现在在车万女仆不存在时自我跳过，而非在类变换阶段崩溃。
- Fixed intermittent Windows 10 startup failures (~60% chance) caused by a class-loading race between the mod's TLM compat class and Touhou Little Maid's own worker thread. TLM compat registration is now deferred to `FMLCommonSetupEvent` and no longer touches TLM classes from `modloading-worker`.
- 修复 Windows 10 上约 60% 概率的启动失败：由本模组的车万女仆兼容类与车万女仆自身工作线程之间的类加载竞态引起。车万女仆兼容注册现在延迟到 `FMLCommonSetupEvent`，不再在 `modloading-worker` 中触及车万女仆的类。


## 4.2.13
### New Features
### 新增功能
- Ported the full 1.20.1 kettle interaction: 1000 mB fluid tank + heat counter, no GUI. Empty-hand left click packs the kettle (items/fluid/heat) into an item; shift + right click dumps items; right click toggles handle/tray support; water bucket/bottle fills the tank; drink items go into recipe slots; other fluid containers route through `FluidItemTile`.
- 完整移植 1.20.1 的茶壶交互：1000 mB 流体罐 + 加热计数，无 GUI。空手左键将茶壶（物品/流体/热量）打包为物品；潜行右键倒出物品；右键切换手柄/托盘支撑；水桶/水瓶注水；饮品物品进入配方槽；其他流体容器走 `FluidItemTile`。
- Added 11 hand-written kettle recipe JSONs (BLACK/GREEN/WHITE/OOLONG_TEA, CORNFLOWER_TEA, GREEN_WATER, TEA_MOCHA, SAIDI_TEA, SAKURA_HONEY_TEA, GENMAI_TEA, SCARLET_TEA).
- 手写了 11 个茶壶配方 JSON（红茶/绿茶/白茶/乌龙茶、矢车菊茶、绿水、摩卡茶、埃及糖茶、樱花蜜茶、玄米茶、红魔馆红茶）。
- Kettle hover tooltip shows `Heating: X%` / `Brewing: X%`.
- 茶壶悬停提示显示 `Heating: X%` / `Brewing: X%`。
- JEI kettle category now shows the tea bottle item as the output instead of a raw fluid.
- JEI 茶壶分类的输出现在显示茶瓶物品，而不是原始流体。
- Restored the boil sound and bubble/steam particles that heated kettles emit.
- 恢复受热茶壶的沸腾音效与气泡/蒸汽粒子。

### Bug Fixes
### 问题修复
- Fixed client crash when REI is installed and any kettle/moka GUI is open. `BasePotMenu` no longer extends `RecipeBookMenu`, so REI's `DefaultRecipeBookExclusionZones` stops probing an unregistered `RecipeBookType` and no longer NPEs during render. The recipe-book side of the pot GUI was unused anyway (JEI/REI/EMI replace it).
- 修复安装 REI 时打开任意茶壶/摩卡壶 GUI 导致客户端崩溃。`BasePotMenu` 不再继承 `RecipeBookMenu`，REI 的 `DefaultRecipeBookExclusionZones` 不再探测未注册的 `RecipeBookType`，也就不再在渲染时 NPE。锅具 GUI 的配方书部分本来就未使用（JEI/REI/EMI 会替换）。


## 4.2.13+1

- Added the missing kettle crafting recipe.
- 补上缺失的茶壶合成配方。
- Fixed the short iron pot crafting recipe.
- 修复矮锅的合成配方。


## 4.2.14
### New Features
### 新增功能
- Added stairs + stairs composition: right-clicking a stair with another material's stair in hand now produces a combined stair. The extra half returns to the player as a vertical slab of the second material.
- 新增楼梯 + 楼梯组合：手持另一种材质的楼梯右键点击一个楼梯会生成组合楼梯。多出来的另一半以竖直半砖形式返还玩家。
- Added `disableCompositeBlocks` client config: hides the Composite Blocks creative tab entries from creative inventory and JEI. Placed blocks and right-click assembly are unaffected. Requires a game restart to take effect.
- 新增 `disableCompositeBlocks` 客户端配置：把组合方块创造模式标签栏和 JEI 中的条目隐藏。已放置方块和右键组装不受影响。需重启游戏生效。
- Added `disableComposeMechanic` server config: disables the right-click compose mechanic entirely. Existing composite blocks are unaffected.
- 新增 `disableComposeMechanic` 服务端配置：完全禁用右键组合机制。已存在的组合方块不受影响。

### Bug Fixes
### 问题修复
- Fixed the compose mechanic being silently broken since porting: `CombinedBlockSet.init()` was never called, so the block-to-set lookup table was empty and no right-click composition worked.
- 修复组合机制自移植以来一直静默失效的问题：`CombinedBlockSet.init()` 从未被调用，导致方块到组的查找表为空，任何右键组合都无效。
- Fixed BIRCH wood type registering `BRICK_STAIRS` as its stair block (copy-paste typo), which prevented birch stairs from participating in any composition.
- 修复桦木类型误将 `BRICK_STAIRS` 注册为其楼梯方块（复制粘贴笔误），此前导致桦木楼梯无法参与任何组合。
- Fixed hats, hairbands and Cirno wings leaking into the Composite Blocks creative tab. The default creative tab is now restored to the main mod tab after composite blocks are registered.
- 修复帽子、发带与琪露诺的翅膀泄漏到组合方块创造标签栏的问题。组合方块注册后，默认创造标签栏现在会被还原到本模组主标签栏。
- Fixed Curios head/back slot definitions clobbering Curios defaults: added the missing `curios:tag` validator so that accessory tooltips correctly show the slot hint and third-party head-accessory mods keep working.
- 修复 Curios 头部/背部槽位定义覆盖 Curios 默认值的问题：补上缺失的 `curios:tag` 校验器，使饰品提示能正确显示槽位信息，第三方头部饰品模组也能继续正常工作。
- Added a Curios can-equip fallback so this mod's hats/hairbands/wings can still be equipped even when another mod attaches a narrow validator to the head slot (e.g. GoetyDelight's doll-only rule).
- 新增 Curios 装备兜底：即使其他模组给头部槽位挂了狭窄的校验器（如 GoetyDelight 的仅玩偶规则），本模组的帽子/发带/翅膀仍然能装备上去。
- Fixed a misleading Curios query name (`hasWings` was used for head-slot checks); consolidated the query and cleaned up related slot-check logic.
- 修复一处误导性的 Curios 查询命名（`hasWings` 之前被用于头部槽位判定）；合并查询逻辑并清理相关槽位检查代码。


## 4.2.15
### Bug Fixes
### 问题修复
- Restored the missing Honey Glazed Cucumber food item, including its Cooking Pot recipe and vegetable-food classification.
- 补回缺失的蜜渍黄瓜（蜜汁黄瓜）食物，包括大汤锅配方与蔬菜类食物分类。
- Fixed Cirno's Wings not granting flight while equipped in the Curios back slot with the Fairy effect active.
- 修复琪露诺的翅膀装备在 Curios 背部槽位时，即使拥有妖精化效果也无法提供飞行能力的问题。


## 4.2.16
### Compatibility
### 兼容性
- Updated the bundled Danmaku API to 3.0.5+7 and aligned it with Gensokyo Legacy, so both mods share one API and one set of danmaku items when installed together.
- 将内置弹幕 API 更新至 3.0.5+7，并与《东方幻想绮谈》使用的版本对齐；同时安装两个模组时会共用同一套 API 与弹幕物品，不再出现两套弹幕。
- Preserved Youkai's Homecoming's graze, power, hitbox, and danmaku restriction mechanics through compatibility hooks for the newer API.
- 通过新版 API 兼容挂钩保留《妖怪们的归家》的擦弹、火力、判定点与弹幕限制机制。
- Restored EntityCulling compatibility: danmaku and lasers are once again excluded from its occlusion and tick culling, preventing visual desync and stutter.
- 恢复 EntityCulling 兼容：弹幕与激光重新排除在其遮挡剔除和实体 tick 剔除之外，避免弹幕显示不同步与卡顿。

### Bug Fixes
### 问题修复
- Fixed the Steamer's status hints showing untranslated translation keys instead of the intended instructions.
- 修复蒸锅状态提示显示为未翻译的文本键，而不是正确操作指引的问题。
- Restored the missing Youkai's Danmaku creative tab after the Danmaku API update and repopulated it with the shared API's danmaku items.
- 恢复弹幕 API 更新后消失的“妖怪们的弹幕”创造模式标签页，并重新加入共用 API 的全部弹幕物品。
- Reorganized the creative inventory: accessories and spell cards now appear under Youkai's Danmaku, all spawn eggs appear under Youkai's Homecoming, and the current custom tab titles now have Simplified Chinese translations.
- 重新整理创造模式物品栏：饰品与符卡现归入“妖怪们的弹幕”，全部刷怪蛋归入“妖怪们的归家”，并补齐当前各自定义标签页的简体中文名称。

### Technical
### 技术优化
- Preserved the earlier projectile safety and performance fixes after the API update: malformed projectile velocity is clamped to zero, and danmaku-to-danmaku collision is explicitly skipped to prevent quadratic collision cost.
- API 更新后继续保留此前的投射物安全与性能修复：异常投射物速度会被归零，并显式跳过弹幕之间的碰撞检测，防止碰撞开销以平方级增长。


## 4.2.17
### Configuration
### 配置
- Added the `enableReputationMechanic` server config for the standalone legacy reputation system; it is disabled by default. While disabled, reputation no longer increases, decreases or decays, and characters treat players as strangers. Existing reputation data is preserved, and the reputation/dialogue system in Gensokyo Legacy is unaffected.
- 新增 standalone 旧声望机制的服务端配置 `enableReputationMechanic`，默认关闭。关闭时声望不再增加、减少或自然衰减，角色会将玩家视为陌生人；已有声望数据会保留，且不影响《东方幻想绮谈》的声望与对话系统。

### Compatibility
### 兼容性
- Fixed the source/flowing registration of drink and sake fluids, allowing Create fluid tanks and basins to correctly recognize and display their contents instead of appearing empty. Existing fluid registry IDs remain unchanged.
- 修复饮品与酒类流体的源流体/流动流体注册，使机械动力的储液罐与分液池能够正确识别并显示内容，不再表现为空流体。现有流体注册 ID 保持不变。
- Added soft-compatible Create filling and item-drain emptying recipes for every registered drink and condiment fluid: normal containers use 250 mB, while placeable large bottles use 1000 mB. Empty containers are returned correctly, and the recipes load only when Create is installed.
- 为所有已注册的饮品与调味料流体补充机械动力注液器和分液池配方：普通容器使用 250 mB，可放置的大瓶使用 1000 mB，并会正确返还空容器。配方仅在安装机械动力时加载，保持软兼容。
- Completed Civillis expulsion compatibility: all 12 Youkai's Homecoming characters are now placed on Civillis' flee-goal whitelist before goals are injected, with a fallback that removes both idle-flee and combat-panic goals when entities enter the world.
- 完善 Civillis 驱逐机制兼容：在驱逐目标注入前，将《妖怪们的归家》的 12 个妖怪与角色实体加入 Civillis 逃离目标白名单；同时保留实体进入世界时的兜底处理，移除闲置逃离与战斗恐慌两种目标。

### Bug Fixes
### 问题修复
- Synchronized Scarlet Tea with the 1.20.1 recipe: it is brewed in the kettle from two black tea leaves and two blood bottles over 100 ticks, producing 1000 mB. Removed the extra fermentation-tank recipe that did not exist in 1.20.1.
- 将红魔馆红茶配方与 1.20.1 同步：在茶壶中使用 2 份黑茶叶与 2 瓶血，经过 100 tick 产出 1000 mB；移除 1.20.1 中不存在的额外发酵罐配方。


## 4.2.18
### Bug Fixes
### 问题修复
- Restored the 1.20.1 Red Velvet Cake behavior. Eating the placed cake or a slice counts toward youkaification, seven slices reassemble a cake, and a whole cake yields seven slices on the cutting board.
- 恢复 1.20.1 的红丝绒蛋糕机制。直接吃蛋糕或单独吃切片都计入妖怪化，7 片可合成 1 个蛋糕，整块蛋糕在砧板上可切出 7 片。
- Fixed a crash when slicing finished sushi on the cuisine board with a Farmer's Delight knife.
- 修复在料理台用农夫乐事的刀切已经做好的寿司时崩溃的问题。
- Restored Rumia's 1.20.1 nest-return behavior. Once she has a home, she follows short waypoints toward it from any distance while active. Returning uses the existing ground and flight navigation. Existing unbound Rumias can adopt the nearest loaded youkai nest within 128 blocks.
- 恢复露米娅在 1.20.1 的归巢行为。绑定巢穴后，走出约 8 格的活动范围就会逐段寻路返回，归巢沿用现有的步行和飞行导航。旧存档中未绑定的露米娅可认领 128 格内最近的已加载妖怪巢穴。
- Grouped accessories, character spell cards, custom spell cards, bullets, and lasers in the Youkai's Danmaku creative tab. Bullets and lasers are ordered by shape and dye color.
- 整理「妖怪们的弹幕」创造标签页的顺序，依次显示饰品、角色符卡、自定义符卡、普通弹幕和激光。弹幕和激光按形状与染料颜色排列。

### Compatibility
### 兼容性
- The maid's Danmaku Battle task uses Touhou Little Maid's Danmaku Attack description and search range. Maid bullets, lasers, and spell cards respect the maid's attack list and ignore lists. Explicitly hostile entries can be hit. When an owner damages a friendly or neutral mob, all of that owner's maids permanently learn to target its entity type, subject to the attack and ignore lists. The server option `maidDanmakuAttackListOnly` restricts damage to listed types and defaults to off.
- 女仆的弹幕战模式沿用车万女仆「弹幕攻击」的说明和索敌范围。女仆的弹幕、激光和符卡遵循原版攻击名单与忽略名单。名单中明确标为敌对的类型可以被命中。主人主动打伤友好或中立生物后，其名下女仆会永久记住该实体类型，并按攻击名单与忽略名单判断能否攻击所有同类。新增服务端配置 `maidDanmakuAttackListOnly`，开启后仅允许攻击名单内的类型，默认关闭。


## 4.2.19
### Bug Fixes
### 问题修复
- Fixed a crash when right-clicking Red Velvet Cake with an item in hand while using Farmer's Delight 1.3.1.
- 修复安装农夫乐事 1.3.1 时，手持物品右键红丝绒蛋糕导致崩溃的问题。
- Restored the rotating spell circles that Touhou characters display in combat.
- 恢复东方角色进入战斗时展开并旋转的法阵。
- Restored per-hit damage caps for Touhou characters. The `enableTouhouCharacterDamageCap` server setting is off by default.
- 修复东方角色的单次伤害上限失效。新增服务端配置「开启东方角色限伤」（`enableTouhouCharacterDamageCap`），默认关闭。
- Fixed ingredient icons spilling outside the stockpot's on-screen hint box.
- 修复大汤锅提示框中的食材图标超出边框的问题。
- Fixed an intermittent client startup crash when Youkai's Homecoming and Gensokyo Legacy initialize the shared projectile renderer.
- 修复与《东方幻想绮谈》同时安装时，共用投射物渲染器初始化偶发崩溃的问题。
- Fixed Curios compatibility so head and back slot definitions merge with other mods and data packs. Tagged accessories now respect Curios and other mods' equip restrictions.
- 修复 Curios 兼容性问题。头饰和背饰槽位定义可与其他模组及数据包合并，带有对应标签的饰品也会遵循 Curios 和其他模组的佩戴限制。
