# MineClash（1.20.1 Forge）

> 在方块世界里，重燃皇室战争的战火。

[![Build](https://github.com/LiziYowo/Mineclash/actions/workflows/build.yml/badge.svg)](https://github.com/LiziYowo/Mineclash/actions/workflows/build.yml)
![Minecraft](https://img.shields.io/badge/Minecraft-1.20.1-3C8527)
![Forge](https://img.shields.io/badge/Forge-47.4.20%2B-DFA059)
![GeckoLib](https://img.shields.io/badge/GeckoLib-4.8.6-2EA44F)
![Version](https://img.shields.io/badge/version-0.8.0--1.20.1-blue)

MineClash 是一个运行于 **Minecraft 1.20.1 / Forge** 的模组，致力于将《部落冲突：皇室战争》式的策略对战体验带入 Minecraft。

本仓库同时维护两个版本：`main` 是 Minecraft 1.21.1 / NeoForge 的主开发分支；当前 `1.20.1` 分支是长期维护的 Forge 移植分支，只在大版本更新时与 `main` 同步。分支职责、版本号、标签和回移流程见 [docs/DUAL_VERSION.md](docs/DUAL_VERSION.md)，加载器与 API 差异见 [docs/BACKPORT_API_NOTES.md](docs/BACKPORT_API_NOTES.md)。

## 模组内容

- **兵种**：来自《皇室战争》的各类作战单位，拥有各自的模型、动画与战斗风格。
- **建筑**：防御塔与城墙等战场建筑，构成攻防的支点。
- **法术**：冻结、晕眩、狂暴等效果与华丽的战斗演出，让局势充满变数。

## 安装

1. Minecraft 1.20.1 + Forge 47.4.20 及以上
2. GeckoLib 4.8.6（1.20.1 的 Forge 版本）
3. 将模组 jar 放入 `mods/` 目录

## 构建

需要 JDK 17；工程使用 Gradle 8.8 wrapper：

```bash
./gradlew build      # 构建模组 jar，产物位于 build/libs/
./gradlew runClient  # 启动开发客户端
./gradlew runServer  # 启动开发专用服务端
./gradlew runData    # 重新生成 1.20.1 标签、模型和音效定义
```

Windows 下可将 `./gradlew` 换成 `gradlew.bat`。如果 ForgeGradle 在配置阶段卡在服务器连通性检查，可临时使用：

```bash
./gradlew build -Dfg.check.certs=false
```

如果改动了数据生成器或实体/伤害类型列表，请重新运行 `runData`。它会按 1.20.1 的布局重新生成 `src/generated/resources`（例如实体类型标签位于 `entity_types/`，以及移除 `data/neoforge`）。

## 维护

- `main`：Minecraft 1.21.1 / NeoForge / Java 21，所有新功能首先进入这里。
- `1.20.1`：Minecraft 1.20.1 / Forge / Java 17，长期回移分支。
- 功能版本回移、冲突处理和发布标签约定以 [docs/DUAL_VERSION.md](docs/DUAL_VERSION.md) 为准。

## 作者

LiziYowo

## 声明

- 本项目为粉丝向非官方作品，与 Supercell 无关联；《皇室战争》及相关名称、角色与素材版权归 Supercell 所有。
- 模组内容采用 All Rights Reserved（见 `gradle.properties`）；模板文件按 `TEMPLATE_LICENSE.txt` 中的 MIT 许可证提供。

---

**English**: MineClash is a Minecraft 1.20.1 Forge mod that aims to bring the strategic battles of Clash Royale into the blocky world. This branch is the long-lived 1.20.1 port; the 1.21.1 NeoForge development branch is `main`.
