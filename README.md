# MineClash

> 在方块世界里，重燃皇室战争的战火。

[![Build](https://github.com/LiziYowo/Mineclash/actions/workflows/build.yml/badge.svg)](https://github.com/LiziYowo/Mineclash/actions/workflows/build.yml)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-3C8527)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.268+-F16436)
![GeckoLib](https://img.shields.io/badge/GeckoLib-4.9.6-2EA44F)
![Version](https://img.shields.io/badge/version-0.8.0--1.21.1-blue)

MineClash 是一个运行于 **Minecraft 1.21.1 / NeoForge** 的模组，致力于将《部落冲突：皇室战争》式的策略对战体验带入 Minecraft。如今，兵种、建筑与法术已齐聚战场；未来，我们将把这里变成每一位指挥官都能挥洒策略的舞台。

## 模组内容

- **兵种**：来自《皇室战争》的各类作战单位，拥有各自的模型、动画与战斗风格。
- **建筑**：防御塔与城墙等战场建筑，构成攻防的支点。
- **法术**：冻结、晕眩、狂暴等效果与华丽的战斗演出，让局势充满变数。

## 未来展望

> 以下为长期愿景，不代表当前版本已全部实现，具体规划会随开发推进调整。

MineClash 的野心不止于把几个角色搬进 Minecraft，而是打造一个完整、耐玩、可持续成长的皇室战争式策略对战平台：

- **完整的卡牌与兵种体系**：持续扩充经典单位与法术，让更多记忆中的卡牌在方块世界登场。
- **真正的策略对战**：围绕卡组构筑、费用管理与投放时机，构建完整的攻防博弈体验。
- **更聪明的战场 AI**：让部队懂得协同、推进、守塔与反击，打出一场场有来有回的战斗。
- **多元对局模式**：从塔防、攻城到军团混战与自定义关卡，让每一种玩法都能找到自己的舞台。
- **更震撼的视听演出**：更精细的模型、动画、粒子、光影与音效，把每一次出手都做成高光时刻。
- **多人对战与服务器生态**：支持联机对抗与服务器玩法，让指挥官之间的较量不再局限于单人世界。
- **开放与社区**：提供更友好的配置与扩展方式，鼓励创作者制作地图、玩法与内容，共同壮大 MineClash 的世界。

我们相信，策略游戏的魅力在于“以小博大”的瞬间。MineClash 想做的，就是把这份魅力装进 Minecraft——让玩家在方块构筑的战场上排兵布阵、见招拆招，体验属于自己的传奇对局。愿它一路成长，成为 Minecraft 策略模组中闪耀的存在。

## 安装

1. Minecraft 1.21.1 + NeoForge 21.1.268 及以上
2. GeckoLib 4.9.6（1.21.1 的 NeoForge 版本）
3. 将模组 jar 放入 `mods/` 目录

## 构建

需要 JDK 21：

```bash
./gradlew build      # 构建模组 jar，产物位于 build/libs/
./gradlew runClient  # 启动开发客户端
```

## 作者

LiziYowo

## 声明

- 本项目为粉丝向非官方作品，与 Supercell 无关联；《皇室战争》及相关名称、角色与素材版权归 Supercell 所有。
- 模组内容采用 All Rights Reserved（见 `gradle.properties`）；NeoForge MDK 模板文件按 `TEMPLATE_LICENSE.txt` 中的 MIT 许可证提供。

---

**English**: MineClash is a Minecraft 1.21.1 NeoForge mod that aims to bring the strategic battles of Clash Royale into the blocky world. Troops, buildings and spells are already on the battlefield, with much more to come.
