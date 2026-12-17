# MineClash

> 这是基于 [LiziYowo/Mineclash](https://github.com/LiziYowo/Mineclash) 的独立开发分支。感谢原作者与贡献者。
>
> 本分支更新了召唤物阵营、卡牌等级接口、战斗标牌和动画兼容。ClashSpell 为可选联动，安装时只保留一份 MineClash。
>
> [开发说明、联动方式与测试步骤](docs/INTEGRATION.zh-CN.md) · [血条绘制](src/main/java/org/liziyowo/mineclash/client/healthbar/arena) · [数值和动画回归](src/test/java/org/liziyowo/mineclash/RegressionChecks.java)

[![Build](https://github.com/bendy17323333-lang/Mineclash/actions/workflows/build.yml/badge.svg)](https://github.com/bendy17323333-lang/Mineclash/actions/workflows/build.yml)
![Minecraft](https://img.shields.io/badge/Minecraft-1.21.1-3C8527)
![NeoForge](https://img.shields.io/badge/NeoForge-21.1.268+-F16436)
![GeckoLib](https://img.shields.io/badge/GeckoLib-4.9.6-2EA44F)
![Version](https://img.shields.io/badge/version-0.8.1--beta.1--1.21.1-blue)

MineClash 是一个运行于 **Minecraft 1.21.1 / NeoForge** 的模组，致力于将《部落冲突：皇室战争》式的策略对战体验带入 Minecraft。

## 模组内容

- **兵种**：来自《皇室战争》的各类作战单位，拥有各自的模型、动画与战斗风格。
- **建筑**：防御塔与城墙等战场建筑，构成攻防的支点。
- **法术**：冻结、晕眩、狂暴等效果与华丽的战斗演出，让局势充满变数。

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

**English**: MineClash is a Minecraft 1.21.1 NeoForge mod that aims to bring the strategic battles of Clash Royale into the blocky world. Troops, buildings and spells are already on the battlefield.
