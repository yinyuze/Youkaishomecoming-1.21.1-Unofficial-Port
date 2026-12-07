# 妖怪们的归家 · Fabric 1.21.1

独立 Fabric 移植开发工程，以 yinyuze 的 NeoForge 4.2.19 为对照。原作及素材来自 lcy0x1 的 [Youkai's Homecoming](https://github.com/Minecraft-LightLand/Youkai-Homecoming)，使用 LGPL-2.1-only，详见 [LICENSE](LICENSE)。

Fabric 模组版本为 `1.0.14`，安装包为 `youkaishomecoming-fabric-1.0.14.jar`。

原作署名、许可和构建源码见 [NOTICE.md](NOTICE.md)。

## 旧存档

先备份原世界，再把副本交给 Fabric 打开。归家的旧弹幕 ID 会转换成 Fabric ID。已验证 NeoForge 4.2.17 副本中的弹幕数量、露米娅声望、发酵罐流体及巢穴。其他模组独有的数据需要对应的 Fabric 版本。测试中确认 NeoForge 农夫乐事的竹篮会丢失，建议在拷贝前先取出其中的物品。原版自定义符卡的编辑参数、旧配方书记录和第三方模组附件尚无迁移保证。

## 饰品槽位

支持 Accessories 和 Emi 的 Trinkets 3.10.0，均为可选联动。联机使用 Trinkets 时，客户端和服务端都需安装对应的 Fabric 1.21.1 版本。发带、帽子和山茶花使用帽子槽，琪露诺的翅膀使用背部槽。

服务端配置 `accessoriesSupportEnabled` 默认开启，同时控制两套饰品槽位的装备效果。两套饰品模组同时安装时，同款物品的额外饰品槽效果只计算一次，原版盔甲槽仍可独立计入。开发环境可用 `gradlew.bat runClient -PwithTrinkets` 启用 Trinkets。

## 构建和测试

需要 Java 21 和 Minecraft 1.21.1。农夫乐事 Refabricated 是硬依赖，开发构建会自动从 Modrinth 获取用于验收的 3.2.4。Windows 上运行 `gradlew.bat build` 校验构建，产物在 `build/libs`。使用 `gradlew.bat runClient` 进入开发客户端，或用 `gradlew.bat runGameTest` 运行服务端弹幕、作物及食物测试。发布 JAR 可安装在独立 Fabric 客户端和服务端。两端都需要 Fabric API 和农夫乐事 Refabricated。发布包内置 GeckoLib 4.8.2，用于魔理沙的原始模型和动画。开发实例位于本工程的 `run` 目录。

创造模式提供「妖怪们的弹幕」创造标签页和灵梦的梦想天生符卡。手持符卡瞄准可见的活体并右键（生存模式消耗一枚红色环玉弹幕，可在创造标签页领取测试），能看到圆形弹幕扩张、收束和追击三个阶段。弹幕由服务端处理碰撞与伤害，客户端渲染三个阶段的颜色。

Fabric 版已接入九张角色符卡、两张自定义符卡、九种形状的普通弹幕和两种激光。潜行并手持自定义符卡右键可编辑参数。完整移植范围和每项道具的验收状态见 [移植计划](PORTING.md)。

创造模式还提供「妖怪们的归家 - 作物」和「妖怪们的归家 - 食物和原料」标签页。豆荚用刀在砧板上处理可得到黄豆，原版冰用镐处理可切成冰块。砧板配方使用农夫乐事 Refabricated。

「厨具和工具」标签页内可找到晒干架。使用切石机将竹块制成晒干架，在白天的露天位置放置海带、树苗或腐肉可晒制。野生咖啡树生成在丛林，咖啡果取种及熟豆研磨使用 Refabricated 的砧板。

蒸锅、蒸笼和蒸笼盖也在「厨具和工具」标签页。把蒸锅放在热源上，用水桶加水，再叠放蒸笼。将土豆放进蒸笼，盖盖可加速出锅。瞄准蒸锅可查看右侧提示，潜行时可查看同一方块内各层食材。客户端配置中的 `infoAlpha` 控制提示框背景不透明度，默认 0.5。

摩卡壶可在热源上冲泡咖啡。单格咖啡粉可冲泡意式浓缩，冲好后可在瓶槽放入玻璃瓶，也可手持空瓶对着壶右键取出。奶油用农夫乐事 Refabricated 的烹饪锅制作。

茶壶可用水桶或水瓶加水。将茶壶置于热源上，放入四朵矢车菊，瞄准茶壶查看加热和煮制进度。煮好后手持玻璃瓶右键装瓶。空手潜行右键可清出原料，空手左键可连同壶内液体搬运。

将干海带、熟米饭和胡萝卜依次右键放到料理台上，用空手右键把海带卷卷起，再用刀右键切成三片。瞄准料理台可查看「下一步」提示。发酵桶空手右键开盖，倒入一桶水和四颗黄豆，再空手右键合盖。发酵完成后桶会自动打开，手持玻璃瓶右键即可装酱油。

玻璃可在切石机做成空大瓶。一只空大瓶和四瓶酱油或蛋黄酱可合成相应的大瓶装调味料。手持大瓶在料理台上添加调味料，每次消耗一小份。满瓶可潜行右键摆放，同种可叠到四瓶，左键取回一瓶。

针叶林可找到野生黄瓜。果实可合成种子，种在耕地后，给幼苗和上方两格接上农夫乐事的绳子。各节成熟后可分别右键采收。黄瓜可在砧板切成黄瓜丝，也可用矮篮收纳整根黄瓜。

在料理台依次右键放上竹子和生米，空手右键合上竹筒，再右键取出。将生竹筒粥放入加水加热的蒸笼并盖盖，熟后取出可直接吃，也可潜行放下再空手右键食用。

开发测试世界可用 `/effect give @s youkaishomecoming:youkaified 600` 验证妖怪化后的擦弹与火力 HUD。灵梦的大蝴蝶结可在「妖怪们的弹幕」创造标签页取得。在开发实例的 `config/youkaishomecoming-server.properties` 将 `reimuHairbandFlightEnable` 改为 `false` 并重启服务端，可关闭佩戴时的创造模式飞行。

使用 `gradlew.bat runGameTest -PdanmakuBenchmark` 可测量 2,000 发弹幕在专用测试服务端的 tick 时间。结果位于 `run/gametest/logs/latest.log`。

开发实例的服务端配置还可调整擦弹倍率、初始资源、火力和资源上限、失误火力损失、Bomb 与残机保护时间。客户端通过 `powerInfoXAnchor`、`powerInfoYAnchor`、`powerInfoXOffset` 和 `powerInfoYOffset` 调整火力 HUD。

开发实例的 `config/youkaishomecoming-server.properties` 可调整 `playerDanmakuCooldown`、`playerLaserCooldown`、`playerSpellCooldown` 和 `playerLaserDuration`，单位为 tick。笔形激光使用普通弹幕冷却。客户端的 `config/youkaishomecoming-client.properties` 可调整激光加色光晕、反向外层与透明度。配置在对应的客户端或服务端重启后生效。

服务端还可调整自定义符卡的 `customSpellMaxDuration`、`ringSpellDanmakuPerItemCost` 和 `homingSpellDanmakuPerItemCost`，默认值分别为 60、32 和 8。玩家加入后会收到当前服务端的时长和耗弹规则。客户端的普通弹幕淡出设置为 `selfDanmakuFading`、`farDanmakuFading`、`fadingStart` 和 `fadingEnd`。
