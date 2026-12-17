# MineClash 联动分支开发指南

本次联动适配了 [MineClash 的独立生命层接口](../src/main/java/org/liziyowo/mineclash/entity/health/HealthLayer.java)。运行环境为 Minecraft 1.21.1、NeoForge 21.1.268、GeckoLib 4.9.6 和 Java 21。ClashSpell 是可选联动。原版和本分支占用同一个模组 ID，实例里只保留一份。

## 一个等级只计算一次

假设要加一张女巫卡。第一步确定单位由哪个模组生成、属性由谁填写。两件事可以分开，但同一项属性只能算一次。

| 来源 | LevelMode | MineClash 负责的工作 |
| --- | --- | --- |
| 原生刷怪蛋、没有模式字段的旧存档 | NATIVE | 沿用本体原有的等级和属性处理 |
| 通过卡牌召唤 MineClash 实体 | CARD | 应用等级倍率，记录出牌玩家，护盾使用相同等级 |
| 外部模组已计算过属性 | EXTERNAL | 显示等级，倍率返回 1 |
| 外部觉醒或英雄单位 | EVOLVED / HERO | 显示对应等级牌，倍率同样返回 1 |

[LevelScale](../src/main/java/org/liziyowo/mineclash/api/LevelScale.java) 定义 1 级倍率为 1，每升 1 级乘 1.1。MineClash 允许 1 至 99 级，联动方可以有更窄的选级范围。11 级倍率约为 2.594。整合时请检查 **实际命中的伤害**，仅看属性栏可能遗漏伤害事件的二次计算。

[TroopStats](../src/main/java/org/liziyowo/mineclash/api/TroopStats.java) 给出两边共用的一级值。生命和伤害按 Minecraft 生命点计，2 点为 1 颗心。

| 单位 | 生命 | 单次伤害 | 护盾 | 远程射程 |
| --- | ---: | ---: | ---: | ---: |
| 小骷髅 | 3 | 3 | 0 | — |
| 野蛮人 | 29 | 7.5 | 0 | — |
| 皇家卫队 | 22 | 5.5 | 10 | — |
| 女巫 | 32 | 5.5 | 0 | 11 格 |

### 直接引用 API

只在服务端创建新单位时调用一次。在把新实体加入世界之前完成初始化。不要在读档回调中再次调用，以免覆盖剩余生命和护盾。

```java
CardLevelApi.bind(unit, cardLevel, LevelMode.CARD, player.getUUID());
// 召唤下一波时单独写入直接召唤者，再用 inherit 传递出牌玩家和等级。
CardLevelApi.inherit(unit, child);
```

可选联动看 [CardLevelApi.advertise](../src/main/java/org/liziyowo/mineclash/api/CardLevelApi.java)。目前只向模组 ID `royalespells` 发送 IMC 消息 `mineclash:cards/v1`，名称保持兼容。接收端检查发送方、协议名和类型，通过 Java 接口消费这些字段。

| 键 | 类型 | 用途 |
| --- | --- | --- |
| scale | IntToDoubleFunction | 计算给定级别的总倍率 |
| bind | BiConsumer&lt;LivingEntity, CompoundTag&gt; | 传入整数 level、字符串 mode 和可选 UUID player。mode 取 card、external、evolved 或 hero |
| controller | Function&lt;Entity, UUID&gt; | 获取出牌玩家，未绑定时为 null |
| stats | Map&lt;String, Map&lt;String, Double&gt;&gt; | 用 skeleton、barbarian、recruit、witch 查询 health、damage、shield、range |

网络同步仍复用一个整数。最低 8 位为等级，其他位为模式。NBT 独立保存 `MineClashLevel`、`MineClashLevelMode`、`MineClashCardOwner`。未知模式回落到原生模式。保留旧 `Level` 读取路径。多人联机请让两端使用同一构建。

## 战斗排查顺序

1. [SquadRelations](../src/main/java/org/liziyowo/mineclash/entity/ai/SquadRelations.java) 只解决“谁与谁是队友”。女巫与自己的仆从共用女巫 UUID，各个波次不会分队。再比较出牌玩家。投射物先追溯一次发射者。不要在这个函数内递归调用双方的 isAlliedTo。
2. [SummonOrders](../src/main/java/org/liziyowo/mineclash/entity/ai/SummonOrders.java) 处理玩家给卡牌单位的指令。[SquadCombat](../src/main/java/org/liziyowo/mineclash/entity/ai/SquadCombat.java) 处理士兵命中时的交战关系。队长、出牌玩家与当前攻击目标是三件事。
3. [WardenTargetMixin](../src/main/java/org/liziyowo/mineclash/mixins/WardenTargetMixin.java) 排除虚化仆从。监守者维护独立的愤怒名单，单独清理普通 Mob 的目标不足以阻止重新锁定。
4. [RangedAttackGoal](../src/main/java/org/liziyowo/mineclash/entity/ai/RangedAttackGoal.java) 用水平圆形射程、高差不超过 6 格和视线判定。前摇和出手时都检查。测试 11 格边界时，直线 11 格和对角线 (7.77, 7.77) 应在范围内，11.01 和 (7.79, 7.79) 在范围外。
5. [ServerPayloadHandler](../src/main/java/org/liziyowo/mineclash/network/ServerPayloadHandler.java) 把调试棒会话限定为该玩家刚右击的实体。提交时复核权限、距离、视线和数据范围，避免把外部实体的显示等级改成与实际属性不一致的数值。

## 客户端与美术

血量动画按可见实体采样，使用游戏刻加帧内插值。近处单位后绘制，护盾和生命分别有各自的受击时间。觉醒皮卡的生命或额外生命**实际增加**时才触发 12 刻的闪光衰减，刷出和单纯改变比例不触发。主生命和可见层全满时，回血闪光播完再收起血条。可通过配置或样式强制常显。

- [HealthLayers.absorb](../src/main/java/org/liziyowo/mineclash/entity/health/HealthLayers.java) 先按受击者等级换算本次伤害，再按宿主声明的顺序扣减各层。真盾能挡住击碎它的那一击，溢出生命只抵扣实际剩余量。原生单位和卡牌单位都只换算一次，外部已缩放单位的倍率为 1。以 2 级单位为例，受到 11 点伤害时先除以 1.1，若剩余 3 点溢出生命，本体只扣 7 点。
- 盾条按 `amount() / maxAmount()` 填充。本体生命分母为实体生命上限。溢出段用自己上限计算比例，再按容量扩展主槽。比如 156 点生命、78 点溢出上限的皮卡，满溢时右侧多半根血条。一击打穿时先收完溢出拖尾，再降主槽。强化只加描边，保留原来的觉醒或英雄牌型。
- [arena](../src/main/java/org/liziyowo/mineclash/client/healthbar/arena) 是默认显示路径。修改血量、护盾、受击、溢出和治疗的显示看 ArenaBarLayer。修改等级牌、皇冠和数字位置看 ArenaBadgeLayer。PlatePainter 只提交顶点。layer 包保留上游图层，支持附属和九宫格贴图样式。
- [BarMotion](../src/main/java/org/liziyowo/mineclash/client/healthbar/BarMotion.java) 只处理时间和比例。可以直接在普通 JVM 中测试。
- [ArenaAtlas.java](../tools/ArenaAtlas.java) 是可编辑的队色图形和数字轮廓。用 JDK 21 在项目根运行 `java tools/ArenaAtlas.java` 重建 PNG。模组运行时只加载图集，不需要系统字体。前 3 行依次为蓝色、红色和可着色底图，最后两行是数字。
- [样式目录](../src/main/resources/assets/mineclash/healthbar/styles) 里 `arena` 为 true 才走内置图集。自定义 JSON 省略该字段即可使用九宫格贴图。等级牌、血槽、护盾可独立覆写。塔仍使用原贴图。内置队色支持记分板，未分队的普通 MineClash 单位默认蓝色。
- 动画控制器在注册阶段声明可触发动作。不要等到第一次渲染时才注册。共享不可变的动画定义，播放进度、冻结姿态和过渡时间留在各自实体上。
- [VanillaPoseFreezeMixin](../src/main/java/org/liziyowo/mineclash/mixins/VanillaPoseFreezeMixin.java) 使用可串联的 WrapOperation。若要再加一个姿态处理器，应保留调用链，避免两个模组独占同一处调用。

## 验证

项目根目录运行 `./gradlew build`。Windows 使用 `.\gradlew.bat build`。只执行计算回归可运行 `./gradlew regressionChecks`。[检查源码](../src/test/java/org/liziyowo/mineclash/RegressionChecks.java) 覆盖五种模式、全部 99 级、重复帧、伤害与护盾分离、恢复和溢出、暂停及时间回退。以下是额外的隔离世界验证，需要另外启动游戏。

| 场景 | 验收方法 |
| --- | --- |
| 两个女巫对战 | 观察至少两波，每个孩子应认同同一女巫与历波同伴。禁止指向己方的攻击指令。区分主动交战与误伤 |
| 监守者与军团 | 士兵先打，核实将军接战。所有士兵虚化后观察 110 刻，确认监守者没有锁回幽灵 |
| 数值与射程 | 两种女巫对测 1、2、11、16、17 级，核实正面、斜向、遮挡和双向实伤。测试原生刷怪蛋和旧档 |
| 动画隔离 | 放两辆小电车，触发一辆的死亡，另一辆应仍能攻击。检查首次渲染之前触发的动作是否注册 |
| 血条 | 普通、觉醒、英雄、持盾四种同框，再看记分板红蓝、护盾破裂、治疗、溢出和满血。用同机位观察 1 位与 2 位等级 |
| 兼容性 | 验证 MineClash 单装及与 ClashSpell 同装。测试整合包需另外检查启动日志中是否发生注入冲突 |
