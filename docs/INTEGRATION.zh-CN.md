# MineClash 联动分支开发指南

本次联动适配了 [MineClash 的独立生命层接口](../src/main/java/org/liziyowo/mineclash/entity/health/HealthLayer.java)。运行环境为 Minecraft 1.21.1、NeoForge 21.1.268、GeckoLib 4.9.6 和 Java 21。ClashSpell 是可选联动。原版和本分支占用同一个模组 ID，实例里只保留一份。

## 一个等级只计算一次

假设要加一张女巫卡。第一步确定单位由哪个模组生成、属性由谁填写。两件事可以分开，但同一项属性只能算一次。

| 来源 | LevelMode | MineClash 负责的工作 |
| --- | --- | --- |
| 原生刷怪蛋、没有模式字段的旧存档 | NATIVE | 沿用本体原有的等级和属性处理 |
| 通过卡牌召唤 MineClash 实体 | CARD | 应用等级倍率，记录出牌玩家，护盾使用相同等级 |
| 外部模组已计算过属性 | EXTERNAL | 保留外部数值，倍率返回 1 |
| 外部觉醒或英雄单位 | EVOLVED / HERO | 保留模式字段，倍率同样返回 1 |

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

可选联动看 [CardLevelApi.advertise](../src/main/java/org/liziyowo/mineclash/api/CardLevelApi.java)。优先向已加载的 `clashspell` 发送一条 `mineclash:cards/v1` 消息。只有旧版本存在时改投 `royalespells`，两者都未安装就跳过。接收端检查发送方、协议名和类型，通过 Java 接口消费这些字段。

| 键 | 类型 | 用途 |
| --- | --- | --- |
| scale | IntToDoubleFunction | 计算给定级别的总倍率 |
| bind | BiConsumer&lt;LivingEntity, CompoundTag&gt; | 传入整数 level、字符串 mode 和可选 UUID player。mode 取 card、external、evolved 或 hero |
| controller | Function&lt;Entity, UUID&gt; | 获取出牌玩家，未绑定时为 null |
| detached | Predicate&lt;Entity&gt; | 可选。显式离队后禁止回用控制者的队色 |
| stats | Map&lt;String, Map&lt;String, Double&gt;&gt; | 用 skeleton、barbarian、recruit、witch 查询 health、damage、shield、range |

等级和模式的网络同步仍复用一个整数。最低 8 位为等级，其他位为模式。NBT 独立保存 `MineClashLevel`、`MineClashLevelMode`、`MineClashCardOwner`。未知模式回落到原生模式。保留旧 `Level` 读取路径。多人联机请让两端使用同一构建。

## 记分板队伍与模型颜色

单装 MineClash 和 GeckoLib 就能使用。管理员或命令方块可以用下面的命令让一名皇家卫队加入队伍并设置外观。执行前请在附近召唤一名卫队。

```mcfunction
/team add orchard17
/team modify orchard17 color green
/team join orchard17 @e[type=mineclash:royal_recruits,sort=nearest,limit=1]
/mineclash teamcolor set orchard17 #19D5A4
/mineclash teamcolor get orchard17
/mineclash teamcolor clear orchard17
```

- `teamcolor` 需要 2 级权限。原版 16 色来自队伍本身，名称可以任取。任意六位 RGB 覆盖阵营色，清除后回到原版设置。无队和队伍未设色都沿用蓝方外观，接口可区分两者。
- 同色两队仍然可交战。手动分到敌对队伍后，同一玩家召唤的两名士兵也会交战，召唤者本人仍受保护。玩家不会被自动加入任何队。
- 仆从优先跟随直接召唤者，再向上追溯控制者。独立召唤者需要编队时创建临时队伍。换队会带上跟随者，手动改派或退出的个体不再跟随自动分配。成员全部消失后只回收模组标记的空队。
- 服务端线程通过 `org.liziyowo.mineclash.api.TeamColors.set(team, 0x19D5A4)` 或 `clear(team)` 修改队伍。用 `resolve(entity)` 查询当前结果，渲染端读 `synced(entity)`。未分队返回 `UNASSIGNED`，无颜色返回 `COLORLESS`。黑色 `0x000000` 是有效值。
- 队伍 RGB 随原版记分板保存。单装写入 `mineclash:team_rgb`。若联动方提供队色接口，服务端存储、实体同步和模型着色都交给同一个联动方。读档时优先使用当前接口的键，同时兼容 `clashspell:team_rgb`、`royalespells:team_rgb` 和独立键。
- 当前贴图的羽饰、制服、腕甲、旗帜等在资源重载时按调色板和 UV 分区生成共享灰度遮罩，渲染时逐实体传入颜色。迷你皮卡的眼部、原生金属、宝石、觉醒紫等保留原色。修改了原贴图调色板的资源包可在单装时提供 `assets/mineclash/textures/team/mineclash/<贴图名>.png`，只在阵营区域使用带明暗的灰度色，其余像素透明。与 ClashSpell 同装时请使用对应版本的联动方资源命名空间。
- 升级前备份世界。客户端与服务端应使用同一构建与相同模组组合。换装另一作者或另一分支的构建前应单独核对实体注册名。

## 战斗排查顺序

1. [SquadRelations](../src/main/java/org/liziyowo/mineclash/entity/ai/SquadRelations.java) 只解决“谁与谁是队友”。先保护直接出牌的玩家。双方都有记分板队伍时比较实际队伍，编队 UUID 和出牌者关系用于未分队的情形。投射物先追溯一次发射者。不要在这个函数内递归调用双方的 isAlliedTo。
2. [SummonOrders](../src/main/java/org/liziyowo/mineclash/entity/ai/SummonOrders.java) 处理玩家给卡牌单位的指令。[SquadCombat](../src/main/java/org/liziyowo/mineclash/entity/ai/SquadCombat.java) 处理士兵命中时的交战关系。队长、出牌玩家与当前攻击目标是三件事。
3. [WardenTargetMixin](../src/main/java/org/liziyowo/mineclash/mixins/WardenTargetMixin.java) 排除虚化仆从。监守者维护独立的愤怒名单，单独清理普通 Mob 的目标不足以阻止重新锁定。
4. [RangedAttackGoal](../src/main/java/org/liziyowo/mineclash/entity/ai/RangedAttackGoal.java) 与 [GenericAttackGoal](../src/main/java/org/liziyowo/mineclash/entity/ai/GenericAttackGoal.java) 共用射程规则：射程来自 `player.entity_interaction_range` 属性（女巫 11、精英火枪手 12、电车 9、冰精灵 8），以攻击者碰撞箱中心为轴的圆柱判定，并检查视线；前摇和出手时都检查。整合时请分别验证直线、斜向、遮挡以及地面/空中目标。
5. [ServerPayloadHandler](../src/main/java/org/liziyowo/mineclash/network/ServerPayloadHandler.java) 把调试棒会话限定为该玩家刚右击的实体。提交时复核权限、距离、视线和数据范围，避免把外部实体的显示等级改成与实际属性不一致的数值。

6. [HealthLayers.absorb](../src/main/java/org/liziyowo/mineclash/entity/health/HealthLayers.java) 先按受击者等级换算本次伤害，再按宿主声明的顺序扣减各层。真盾能挡住击碎它的那一击，溢出生命只抵扣实际剩余量。原生单位和卡牌单位都只换算一次，外部已缩放单位的倍率为 1。以 2 级单位为例，受到 11 点伤害时先除以 1.1，若剩余 3 点溢出生命，本体只扣 7 点。

## 客户端动画

- 动画控制器在注册阶段声明可触发动作。不要等到第一次渲染时才注册。共享不可变的动画定义，播放进度、冻结姿态和过渡时间留在各自实体上。
- [VanillaPoseFreezeMixin](../src/main/java/org/liziyowo/mineclash/mixins/VanillaPoseFreezeMixin.java) 使用可串联的 WrapOperation。若要再加一个姿态处理器，应保留调用链，避免两个模组独占同一处调用。

## 验证

项目根目录运行 `./gradlew build`。Windows 使用 `.\gradlew.bat build`。只执行计算回归可运行 `./gradlew regressionChecks`。[检查源码](../src/test/java/org/liziyowo/mineclash/RegressionChecks.java) 覆盖五种模式、全部 99 级、等级换算、护盾破裂和溢出生命抵扣。以下是额外的隔离世界验证，需要另外启动游戏。

| 场景 | 验收方法 |
| --- | --- |
| 两个女巫对战 | 观察至少两波，每个孩子应认同同一女巫与历波同伴。禁止指向己方的攻击指令。区分主动交战与误伤 |
| 监守者与军团 | 士兵先打，核实将军接战。所有士兵虚化后观察 110 刻，确认监守者没有锁回幽灵 |
| 数值与射程 | 两种女巫对测 1、2、11、16、17 级，核实正面、斜向、遮挡和双向实伤。测试原生刷怪蛋和旧档 |
| 动画隔离 | 放两辆小电车，触发一辆的死亡，另一辆应仍能攻击。检查首次渲染之前触发的动作是否注册 |
| 兼容性 | 验证 MineClash 单装及与 ClashSpell 同装。测试整合包需另外检查启动日志中是否发生注入冲突 |
