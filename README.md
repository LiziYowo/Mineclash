# MineClash

> 在方块世界里，重燃皇室战争的战火。

[![Build](https://github.com/LiziYowo/Mineclash/actions/workflows/build.yml/badge.svg)](https://github.com/LiziYowo/Mineclash/actions/workflows/build.yml)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-3C8527)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.268+-F16436)
![GeckoLib](https://img.shields.io/badge/GeckoLib-4.9.6-2EA44F)
![Version](https://img.shields.io/badge/version-0.9.x--1.21.1-blue)

MineClash 是一个运行于 **Minecraft 1.21.1 / NeoForge** 的模组，致力于将《部落冲突：皇室战争》式的策略对战体验带入 Minecraft。

## 模组内容

- **兵种**：来自《皇室战争》的各类作战单位，拥有各自的模型、动画与战斗风格。
- **建筑**：防御塔与城墙等战场建筑，构成攻防的支点。
- **法术**：冻结、晕眩、狂暴等效果与华丽的战斗演出，让局势充满变数。

## 手牌与仓库

轻按数字 1 左边的反引号键展开手牌，再次轻按切换物品栏与手牌，长按打开仓库，Esc 收起。用数字键或滚轮选格，右键使用。白雾沿准星连续移动，受阻的队员会向队伍中心靠拢。详见[组牌、联动、按键与资源包](docs/HAND.zh-CN.md)。

## 安装

1. Minecraft 1.21.1 + NeoForge 21.1.268 及以上
2. GeckoLib 4.9.6（1.21.1 的 NeoForge 版本）
3. 将模组 jar 放入 `mods/` 目录

ClashSpell 为可选联动，安装时只保留一份 MineClash。单装也支持[组队和模型染色](docs/INTEGRATION.zh-CN.md#记分板队伍与模型颜色)。

## 构建

需要 JDK 21：

```bash
./gradlew build      # 构建模组 jar，产物位于 build/libs/
./gradlew runClient  # 启动开发客户端
```

[开发说明、联动方式与测试步骤](docs/INTEGRATION.zh-CN.md) · [数值和伤害回归](src/test/java/org/liziyowo/mineclash/RegressionChecks.java)

## 双版本维护

本仓库同时维护 Minecraft 1.21.1 / NeoForge（当前 `main` 分支）和 Minecraft 1.20.1 / Forge（`1.20.1` 分支）。功能开发先进入 `main`，`1.20.1` 分支只在大版本更新时合并主分支发布标签。分支职责、版本与标签约定、回移流程和 Forge 1.20.1 API 差异见 [docs/DUAL_VERSION.md](docs/DUAL_VERSION.md) 与 [docs/BACKPORT_API_NOTES.md](docs/BACKPORT_API_NOTES.md)。

## 作者

LiziYowo

## 声明

- 本项目为粉丝向非官方作品，与 Supercell 无关联；《皇室战争》及相关名称、角色与素材版权归 Supercell 所有。
- 模组内容采用 All Rights Reserved（见 `gradle.properties`）；NeoForge MDK 模板文件按 `TEMPLATE_LICENSE.txt` 中的 MIT 许可证提供。

---

**English**: MineClash is a Minecraft 1.21.1 NeoForge mod that aims to bring the strategic battles of Clash Royale into the blocky world. Troops, buildings and spells are already on the battlefield.
