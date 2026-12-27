# MineClash 双版本维护

本仓库同时维护两个 Minecraft 版本：

| 分支 | 目标 | 定位 |
| --- | --- | --- |
| `main` | Minecraft 1.21.1 / NeoForge / Java 21 | 主开发分支。所有新功能和常规修复先进入这里。 |
| `1.20.1` | Minecraft 1.20.1 / Forge 47.4.20+ / Java 17 | 长期回移分支。只在功能版本发布时从 `main` 同步，不逐提交回移。 |

`1.20.1` 分支与 `main` 共享 Git 历史。回移采用合并 `main` 发布标签的方式，保留合并记录，不使用 rebase，也不要强制推送历史。

## 版本与发布标签

- 主版本：`<base>-1.21.1`，例如 `0.9.0-1.21.1`。
- 回移版本：`<base>-1.20.1`，例如 `0.9.0-1.20.1`。
- 发布标签：`v<version>`，例如 `v0.9.0-1.21.1`、`v0.9.0-1.20.1`。
- 本文把 `X.Y.0` 功能版本视为回移单位；`X.Y.Z`（`Z > 0`）的补丁默认不逐个人工回移，除非维护者明确决定需要 1.20.1 热修复。
- 1.20.1 的版本号、`mods.toml` 依赖、Java 17 和 ForgeGradle 配置始终以 `1.20.1` 分支为准；合并主版本时不要用主分支的 NeoForge 构建文件覆盖它们。

## 日常工作流

1. 功能、重构和修复在 `main` 上完成，并在 1.21.1 上构建和验证。
2. 只有功能版本发布时才执行回移，不在每个主分支提交后立即同步。
3. 1.20.1 自身可以接收只在 Forge 1.20.1 出现的修复，但修复后要判断是否需要在 `main` 上重做。
4. 如果回移过程中发现主分支的模块边界让某类改动反复产生冲突，优先在 `main` 上把它们抽成更容易跨版本维护的边界；不要只在 1.20.1 分支堆叠差异。

## 功能版本回移流程

以 `main` 发布 `0.9.0-1.21.1` 为例：

1. 在 `main` 上完成发布验证，打标签 `v0.9.0-1.21.1`。
2. 基于 `1.20.1` 创建回移分支，例如 `sync/0.9.0`，或直接在 `1.20.1` 上创建一个回移 PR。
3. 合并发布标签：

   ```bash
   git switch 1.20.1
   git pull --ff-only
   git switch -c sync/0.9.0
   git merge --no-ff v0.9.0-1.21.1
   ```

4. 处理冲突。构建文件和加载器适配永远保留 `1.20.1` 的实现；业务代码、资源、数据定义优先接受 `main` 的新内容，再按 `docs/BACKPORT_API_NOTES.md` 适配。
5. 将 `gradle.properties` 的 `mod_version` 改为 `0.9.0-1.20.1`，检查 `mods.toml` 和 GeckoLib 依赖。
6. 运行 `./gradlew runData` 与 `./gradlew build`，再跑客户端和专用服务端冒烟验证。
7. 在合并结果上打标签 `v0.9.0-1.20.1`，发布 1.20.1 版本。
8. 只有同时适用于 1.21.1 的修复才回灌 `main`，不要在合并提交里把 1.20.1 专用代码带回主分支。

合并时如果主分支同时有大量新提交，先把回移分支和发布标签对齐，再开始适配；不要把“升级主分支依赖”和“回移功能”塞进同一个提交。

## 冲突时的文件所有权

以下内容在 `1.20.1` 分支上属于版本专用配置，合并时优先保留回移分支：

- `build.gradle`、`settings.gradle`、`gradle.properties`、Gradle wrapper；
- `src/main/resources/META-INF/mods.toml`（主分支使用 NeoForge 的元数据文件）；
- `src/main/resources/pack.mcmeta`（Forge 1.20.1 的模组资源包元数据；主分支 NeoForge 不需要，合并时要保留）；
- `.github/workflows/` 中的 Java 17 / Forge 构建配置；
- `mineclash.mixins.json` 中的 `refmap`、`JAVA_17` 和 1.20.1 目标方法；
- `1.20.1` 分支上的 Forge 网络、注册、事件、同步数据、渲染适配和 Forge 专用 mixin。
- `src/generated/resources` 是版本专用产物：1.20.1 的实体类型标签位于 `data/<namespace>/tags/entity_types/`（复数），1.21.1 位于 `data/<namespace>/tags/entity_type/`（单数）。回移合并后必须在本分支运行 `runData`，不要直接保留 `main` 的生成结果。

业务类保持与 `main` 相同的包路径、类名和文件路径。回移时不要顺手改包名、拆模块或做与 1.21.1 无关的重构，否则下一次合并会被无关差异放大。

## 构建与验证

- `main`：JDK 21，运行 `./gradlew build` / `./gradlew runClient`。
- `1.20.1`：JDK 17，运行 `./gradlew build` / `./gradlew runClient` / `./gradlew runServer` / `./gradlew runData`。ForgeGradle 6 的 Gradle 运行本身必须使用 JDK 17；不要用较新的 JDK 直接启动 wrapper。
- `1.20.1` 的最低 Forge 版本为 47.4.20：使用 47.3.10+ 的 `FMLJavaModLoadingContext` 构造器注入，以及 47.4.x 的 `ResourceLocation` 工厂方法。如果 ForgeGradle 在配置阶段卡在服务器连通性检查，可在命令后加 `-Dfg.check.certs=false` 临时跳过。
- 每次回移至少验证：
  - 客户端能进入世界，注册表没有缺失项；
  - 刷怪蛋、实体动画、HUD、法术特效和调试编辑器可用；
  - 专用服务端能启动，数据包同步和网络消息正常；
  - 生命层、护盾/溢出生命、等级减伤和状态效果时序与 1.21.1 的对应行为一致。

## 本地同时打开两个版本

推荐用一个额外的 Git worktree，让主目录保持 1.21.1：

```bash
git worktree add .worktrees/1.20.1 1.20.1
```

`.worktrees/` 应作为本地忽略目录处理。工作完成后可以单独移除 worktree，而 `1.20.1` 分支本身继续留在仓库里。
