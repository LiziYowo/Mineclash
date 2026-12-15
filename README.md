# MineClash

> 把《部落冲突：皇室战争》（Clash Royale）的角色、防御塔与战斗表现带进 Minecraft。

[![Build](https://github.com/LiziYowo/Mineclash/actions/workflows/build.yml/badge.svg)](https://github.com/LiziYowo/Mineclash/actions/workflows/build.yml)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-3C8527)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.268+-F16436)
![GeckoLib](https://img.shields.io/badge/GeckoLib-4.9.6-2EA44F)
![Version](https://img.shields.io/badge/version-0.8.0--1.21.1-blue)

MineClash 是一个面向 **Minecraft 1.21.1 / NeoForge** 的模组：它把《皇室战争》中的兵种、防御塔、状态效果与战斗演出做进了原版世界。生物使用 GeckoLib 驱动模型与动画，拥有各自的攻击 AI、音效、投射物和状态表现，并支持等级、觉醒/勇者形态等成长要素。

## 项目信息

| 项目 | 内容 |
| --- | --- |
| 模组 ID | `mineclash` |
| 版本 | `0.8.0-1.21.1` |
| Minecraft | 1.21.1 |
| 加载器 | NeoForge 21.1.268 及以上（1.21.1） |
| 必需依赖 | GeckoLib 4.9.6（NeoForge 1.21.1，需单独安装） |
| Java | 21 |
| 作者 | LiziYowo、YangXuKun、4y4u、AX_ZHANG、LieNiaoBiBai |
| 许可证 | All Rights Reserved（模组内容）；NeoForge MDK 模板文件为 MIT |

## 特性

### 皇室战争风格生物

- 20+ 种兵种：野蛮人、野蛮人精锐、炸弹兵、皮卡超人、迷你皮卡、超级迷你皮卡、超级骑士、戈仑石人、瓦尔基里、盖世武僧、女巫、骷髅兵、骷髅守卫、格里上将（骷髅军团）、冰雪精灵、电击车小队、精英火枪手、皇家卫队、野猪骑士、塔楼公主等。
- 使用 **GeckoLib** 制作并驱动模型、贴图与骨骼动画，配有独立的攻击/受击/脚步音效。
- 自定义 AI：近战、远程、投掷、召唤等行为。例如会召唤骷髅仆从的女巫与格里上将，其仆从会跟随并保护召唤者；戈仑石人拥有 7 档体型与名称（从戈仑石人到戈仑泰坦）。
- **等级系统**：生物等级范围 1–99，属性按 `1.1^(等级-1)` 成长；稀有度越高，最低等级越高。
- **觉醒 / 勇者形态**：部分生物可进入觉醒（Evolved，使用魔法碎片或调试界面）或勇者（Heroic，调试界面）形态，两种形态互斥；部分勇者生物拥有专属技能。不同生物的支持情况不同。

### 建筑与塔

- **国王塔（King's Tower）**、**皇家塔（Crown Tower）**、**城墙（Wall）** 以及塔楼公主（Tower Princess）等塔上单位。
- 国王塔支持通过 NBT 配置按“经验值”阶段刷出生物的列表（`SpawnXp`、`SpawnRadius`、`SpawnDelay`、`HarmSpawn`、`Spawns`），可用于自定义关卡与玩法。
- 城墙为高生命值的防御性建筑实体。

### 状态效果与战斗演出

- **冻结（Freeze）**：目标被完全定身，动作与动画定格；靠近火、熔岩等热源会融化，冰冻期间会被灭火；附带霜冻粒子与冰壳渲染。
- **晕眩（Stun）**：目标无法移动/转向，动画定格，并伴随视野收窄效果。
- **狂暴（Rage）**：每级提升 30% 移动与攻击速度，动画同步加速，附带紫色光晕与体积放大（1.1× 平滑过渡）。
- 模组自定义的伤害类型（重击、电击、冻结、龙卷风、炸弹等）与专属死亡消息。
- 自定义投射物与 VFX：箭矢、火枪子弹、魔法弹、火球、炸弹、龙卷风、冲击波、闪电束、冰爆、治疗蝴蝶等；包含自定义体积 VFX 着色器与相机震动。
- 客户端头顶血条与等级徽章，可使用队伍颜色，并可配置显示时机。

### 物品与调试工具

- **魔法碎片（Wild Shard）**：右键可觉醒的 MineClash 生物，使其进入觉醒形态（播放音效）。
- **火枪子弹（Musket Bullet）**：模组物品。
- **刷怪蛋**：大多数生物拥有刷怪蛋，统一收录在原版“刷怪蛋”创造模式物品栏中。
- **生物调试界面**：手持原版调试棒右键任意生物，可调整等级（1–99）；对 `ClashMob` 还可切换觉醒/勇者形态。修改会实时同步到服务端。

## 安装

1. 安装 Minecraft 1.21.1 与 NeoForge 21.1.268 或更高版本（1.21.1 分支）。
2. 安装 GeckoLib 4.9.6（1.21.1 的 NeoForge 版本）。
3. 将 MineClash 的 jar 放入 `mods/` 文件夹。

## 从源码构建

需要 **JDK 21**（Gradle Wrapper 为 8.13；请确保 Gradle 本身也以 JDK 21 运行）。

```bash
git clone https://github.com/LiziYowo/Mineclash.git
cd Mineclash

# 构建模组 jar → build/libs/mineclash-0.8.0-1.21.1.jar
./gradlew build

# 启动开发客户端
./gradlew runClient

# 重新生成数据（输出到 src/generated/resources）
./gradlew runData
```

Windows 下把 `./gradlew` 换成 `gradlew.bat`。

## 配置

客户端配置位于 `config/mineclash-client.toml`：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `enableHealthDisplay` | `true` | 头顶 HUD 总开关 |
| `enableHealthBar` | `true` | 是否渲染血条 |
| `enableLevelBadge` | `true` | 是否渲染等级徽章 |
| `alwaysRenderHealthBar` | `false` | 为 `false` 时仅在受伤后显示血条 |
| `alwaysRenderLevel` | `true` | 为 `false` 时仅在等级大于 1 时显示等级徽章 |
| `barsFollowTeamColor` | `true` | 血条使用实体的队伍颜色 |

## 当前状态

- 版本 `0.8.0-1.21.1`，仍在持续开发中，内容与数值可能继续调整。
- 生物目前通过刷怪蛋、`/summon` 或调试界面获得，尚未配置自然生成；部分实体（如野猪骑士、塔楼公主、骷髅仆从）没有刷怪蛋，可使用 `/summon mineclash:<id>`。
- GeckoLib 为运行时必需依赖，但模组不会自动检查该依赖，请务必自行安装对应版本。

## 项目结构

```
src/main/java/org/liziyowo/mineclash/
├── entity/          生物、建筑、投射物与 AI
├── client/          渲染器、GUI、客户端事件与图层
├── effect/          自定义状态效果
├── item/            物品
├── mixins/          对原版 / GeckoLib 的 Mixin 扩展
├── network/         网络包
├── datagen/         数据生成
└── vfx/             视觉特效
src/main/resources/       模型、动画、贴图、音效、语言与数据
src/generated/resources/  数据生成产物
.github/workflows/        GitHub Actions 自动构建
```

## 作者

LiziYowo、YangXuKun、4y4u、AX_ZHANG、LieNiaoBiBai

## 声明

- 本项目是粉丝向的非官方作品，与 Supercell 无任何关联；《皇室战争》及相关名称、角色与素材版权归 Supercell 所有。
- 模组代码与资源默认采用 `All Rights Reserved`（见 `gradle.properties`）；由 NeoForge MDK 模板提供的文件按 `TEMPLATE_LICENSE.txt` 中的 MIT 许可证提供。

## English

MineClash brings Clash Royale-inspired troops, towers, status effects and combat effects to Minecraft 1.21.1 (NeoForge + GeckoLib). Install it alongside GeckoLib 4.9.6 for 1.21.1. Build with JDK 21: run `./gradlew build`, the jar is written to `build/libs/`.
