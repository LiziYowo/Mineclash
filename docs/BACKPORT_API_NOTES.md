# 1.20.1 回移 API 备忘

这份备忘记录把 1.21.1 / NeoForge 代码回移到 1.20.1 / Forge 时最容易重复踩到的 API 差异。回移新功能时先按这里改，再用编译结果补漏。

## 工程与加载器

| 1.21.1 NeoForge | 1.20.1 Forge |
| --- | --- |
| `net.neoforged.*` | 对应的 `net.minecraftforge.*` |
| `@Mod` 构造器注入 `IEventBus`/`ModContainer` | `@Mod` 构造器注入 `FMLJavaModLoadingContext`（Forge 47.3.10+），用 `context.getModEventBus()` |
| `NeoForge.EVENT_BUS` | `MinecraftForge.EVENT_BUS` |
| `@EventBusSubscriber` | `@Mod.EventBusSubscriber`；MOD 总线事件必须显式写 `bus = Mod.EventBusSubscriber.Bus.MOD` |
| `DeferredHolder<T, R>` | `RegistryObject<R>` |
| `DeferredRegister.Items` / `DeferredItem` | `DeferredRegister<Item>` / `RegistryObject<Item>` |
| `DeferredSpawnEggItem` | `ForgeSpawnEggItem` |
| `ModConfigSpec` | `ForgeConfigSpec` |
| `ModLoadingContext.registerConfig(...)` | 在构造器里 `context.registerConfig(ModConfig.Type.CLIENT, spec)`，`context` 为注入的 `FMLJavaModLoadingContext` |
| `neoforge.mods.toml`，依赖使用 `type = "required"` | `mods.toml`，依赖使用 `mandatory = true` |
| 元数据里的 `[[mixins]]` | 由 MixinGradle 的 `mixin { config ... }` 注册 |
| `RegisterPayloadHandlersEvent`/`PayloadRegistrar` | `SimpleChannel`/`NetworkRegistry` |

`RegistryObject` 不实现 `Holder`。原来把 `DeferredHolder` 直接传给接收 `Holder<MobEffect>`、`Holder<Attribute>` 的 1.21 API 的地方，回移后要显式调用 `.get()`，并把变量类型改成对应注册表对象。

> 本项目最低 Forge 版本为 47.4.20：`FMLJavaModLoadingContext` 构造器注入需要 47.3.10+，而代码直接使用 Forge 47.4.x 才提供的 `ResourceLocation.fromNamespaceAndPath` / `withDefaultNamespace`。如果以后要兼容更老的 47.x，需要同时替换这些工厂方法并把主类改回无参构造器。

- 1.20.1 Forge 的模组资源包需要 `src/main/resources/pack.mcmeta`（`pack_format` = 15）。缺少它时，客户端记录 `Missing metadata in pack mod:mineclash`，Forge 会跳过整个模组资源包，导致物品模型、`sounds.json`、自定义 shader 等通过资源管理器加载的内容全部缺失；主类仍可加载，`runData` 也能成功，所以这个问题只能在客户端启动日志里发现。主分支 NeoForge 不需要这个文件，合并时保留 1.20.1 的版本。

## 构建

- 目标：Forge 47.4.20+、Minecraft 1.20.1、JDK 17、ForgeGradle 6、MixinGradle、GeckoLib 4.8.x。
- Gradle 8.8 的 wrapper 和本工程要使用的 JDK 必须匹配；用 JDK 25 直接运行 wrapper 会失败。
- 主类使用 `@Mod` 构造器注入 `FMLJavaModLoadingContext`，通过它取得 mod 事件总线并注册配置；不要再用 `FMLJavaModLoadingContext.get()` / `ModLoadingContext.get()`。这两个方法和 `new ResourceLocation(...)` 在 47.4.20 中标记为 forRemoval，会直接被当前编译链当作错误。
- ForgeGradle 6.0.54 在配置阶段会检查 `maven.minecraftforge.net` 与 `libraries.minecraft.net` 的连通性。网络受限时可能长时间挂起；临时跳过可用 `./gradlew build -Dfg.check.certs=false`（仅关闭这项服务器检查，依赖解析仍照常进行）。
- `mods.toml` 的 `loaderVersion` 是 javafml 语言加载器版本（1.20.1 Forge 线为 `[47,)`），不是 Forge 完整版本。不要把它写成 `[47.4.20,)`，否则启动时会报 `Missing language javafml version ... found 47`。最低 Forge 版本由 `[[dependencies."mineclash"]]` 中 `modId = "forge"` 的 `versionRange` 控制。
- Mixin 配置：`compatibilityLevel = JAVA_17`、`refmap = mineclash.refmap.json`、`minVersion = 0.8`；构建脚本需要 MixinGradle 和 `annotationProcessor 'org.spongepowered:mixin:0.8.5:processor'`。
- 依赖：`geckolib-forge-1.20.1:4.8.6` 和 `com.eliotlash.mclib:mclib:20`。
- Forge 47.4.20 的映射包含 `ResourceLocation.fromNamespaceAndPath` 等 1.21 才加入的工厂方法；本项目因此以 47.4.20 为最低版本。更老的 47.x 需要改回构造器。

## 实体同步数据

1.21.1：

```java
protected void defineSynchedData(SynchedEntityData.Builder builder) {
    builder.define(DATA, defaultValue);
}
```

1.20.1：

```java
protected void defineSynchedData() {
    this.entityData.define(DATA, defaultValue);
}
```

`SynchedEntityData.defineId(...)` 和 `EntityDataSerializers` 的基础类型在两边都存在，不需要改。注入 `LivingEntity#defineSynchedData` 的 mixin 要改成无参方法的 `@Inject`，并通过 `getEntityData().define(...)` 注册字段。实体类里静态 accessor 的定义位置不变。

## 事件

- `LivingIncomingDamageEvent`：Forge 1.20.1 没有。按语义改挂 `LivingAttackEvent`（伤害结算前、可取消）或 `LivingHurtEvent`（减伤后、吸收前），并重新验证冻结免疫、等级倍率和护盾层的时序。
- `LivingDamageEvent.Pre` / `getNewDamage()` / `setNewDamage()`：Forge 1.20.1 只有 `LivingDamageEvent`，提供 `getAmount()` / `setAmount()`；具体应挂在 `LivingHurtEvent` 还是 `LivingDamageEvent` 取决于是否要排在原版伤害吸收和护甲之后。生命层/溢出生命属于高回归风险逻辑，必须单独验证。
- `LivingChangeTargetEvent`：1.20.1 使用 `getNewTarget()` / `setNewTarget()`，不是 `getNewAboutToBeSetTarget()` / `setNewAboutToBeSetTarget()`。
- `EntityTickEvent.Post`：Forge 1.20.1 没有通用实体 tick 后置事件。持续型逻辑改 `LivingEvent.LivingTickEvent`、`TickEvent.LevelTickEvent` 自行遍历，或新增 mixin；不要假装存在同名事件。
- `ClientTickEvent.Post`：改成 `TickEvent.ClientTickEvent`，判断 `event.phase == TickEvent.Phase.END`。
- `OnDatapackSyncEvent`：1.20.1 使用 `getPlayer()` / `getPlayerList().getPlayers()`，不是 `getRelevantPlayers()`。
- `EntityJoinLevelEvent`、`ClientPlayerNetworkEvent.LoggingOut`、`ComputeFovModifierEvent` 等在 1.20.1 有对应物，注意包名从 `net.neoforged.neoforge` 换到 `net.minecraftforge`。
- 实体生命周期：`onAddedToLevel()` 改为 `onAddedToWorld()`（并保留 `super` 调用）；`getDefaultDimensions(Pose)` 改为重写 `getDimensions(Pose)`。

事件注册注解要逐个检查总线。1.20.1 的默认总线是游戏总线；声明了 MOD 事件（注册、属性创建、渲染器注册、数据生成等）的类必须显式使用 `Bus.MOD`，否则事件不会注册。

- 所有 `@SubscribeEvent` 方法必须是 `public`。1.20.1 的 EventBus 在模组构造阶段会拒绝 private 方法，报 `Illegal private member annotated as @SubscribeEvent`；这种错误发生在运行时，编译阶段看不出来。
- Forge 额外添加、不在 1.20.1 SRG 映射中的方法（如 `Entity#onAddedToWorld`）注入时必须写 `@Inject(..., remap = false)`，否则 Mixin AP 会报 `Unable to locate obfuscation mapping`。项目中的 `EntityLifecycleMixin` 已按此处理。

## 其他常见 API 差异

- `Entity#getTeam()` / `LivingEntity#getTeam()` 返回 `Team`，不是 `PlayerTeam`；`Team` 已有 `getColor()` 和 `getPlayers()`。
- `LivingEntity#getHitbox()` 不存在，使用 `getBoundingBox()`；`EntityDimensions.width()` / `height()` 是字段，写 `.width` / `.height`。
- 1.20.1 的 `Minecraft#level` 字段类型就是 `ClientLevel`，不要再写 `mc.level instanceof ClientLevel`；直接判空后使用。
- `Player#disableShield()` 在 1.20.1 接收一个 `boolean` 参数（例如 `disableShield(true)`）。
- `Mob#playAttackSound()` 在 1.20.1 不存在。模组的 `playAttackSound()` 保留为普通方法（不要写 `@Override`），由 `ClashMeleeMob#doHurtTarget` 显式调用。
- `Mob#finalizeSpawn` 在 1.20.1 多一个末尾的 `@Nullable CompoundTag` 参数；所有覆盖器和调用点都要补齐。
- `SpawnPlacements#isSpawnPositionOk(...)` 不存在；可用 `SpawnPlacements.getPlacementType(type).canSpawnAt(level, pos, type)` 只做位置/放置规则检查，避免 `checkSpawnRules` 额外施加光照等生成条件。
- `Level#playLocalSound(Entity, ...)` 不存在；改用坐标重载或 `BlockPos` 重载。
- `LivingEntity#getCurrentSwingDuration()` 在 1.20.1 是 private，无法 override。`KnightZombie` 的挥臂时长由 1.20.1 专用的 `LivingEntitySwingDurationMixin` 注入该私有方法返回 12。
- `ThrowableProjectile#getDefaultGravity()` 不存在；覆盖 `getGravity()` 并返回 `float`。
- `AbstractArrow#doKnockback(...)` 不存在；`TowerPrincess` 的箭矢改用 `setKnockback(0)` 实现不造成额外击退。
- 1.20.1 没有 `ProjectileDeflection` 与 `Projectile#onDeflection`。`Monk` 的偏转表现合并到 `hurt` 的投射物分支（并额外 `setOwner(this)`）；`MusketBullet` 不再有 deflect 回调，`deflected` 标志因此暂不会置位。
- `AbstractHurtingProjectile(EntityType, LivingEntity, Vec3, Level)` 不存在；`MagicBall` 改用带 owner 的 `(EntityType, LivingEntity, double, double, double, Level)` 构造器，把 `Vec3` 三个分量作为方向传入（1.20.1 会归一化到 0.1 的加速度），并把 `hitTargetOrDeflectSelf` 换成 `onHit`。
- `Entity#lerpTo` 在 1.20.1 是 7 参数（末尾 `boolean teleport`），且没有 `lerpPositionAndRotationStep`；`HealingOrb` 自己按 `Mth.lerp` / `Mth.rotLerp` 逐 tick 插值。
- `EntityRenderer#getShadowRadius` 不存在；用可变的 `shadowRadius` 字段，在 `render` 开头计算并在调用 `super.render` 前赋值（见 `GolemRenderer`）。
- NeoForge 的 `EventHooks.onMobSplit` 不存在；`Golem` 分裂后的子实体直接 `addFreshEntity`。
- 1.20.1 的 `Mob#doHurtTarget` 使用 `EnchantmentHelper.getDamageBonus` / `getKnockbackBonus` / `getFireAspect` / `doEnchantDamageEffects`；不要在实体攻击中直接调用 1.21 的 `modifyDamage` / `doPostAttackEffects`。
- Forge 的 `DeferredRegister` 没有 `getNamespace()`（只有 `getRegistryName()`，且返回的是注册表名，不是模组命名空间）；需要命名空间时在调用方保存 modId。

## 属性与状态效果

- 1.20.1 的自定义属性注册和查找使用 `ForgeRegistries.ATTRIBUTES`。`BuiltInRegistries.ATTRIBUTE` 已被标记为弃用，不能指望它解析 Forge 模组的自定义属性。
- `AttributeModifier` 使用 `UUID + String name` 构造；操作枚举是 `ADDITION` / `MULTIPLY_BASE` / `MULTIPLY_TOTAL`。1.21 的 `ResourceLocation` 构造和 `ADD_VALUE` 等枚举不能直接照搬。需要稳定 ID 时，从模组命名空间字符串生成确定性 UUID。
- `AttributeInstance` 没有 `addOrUpdateTransientModifier(...)`，也没有按 `ResourceLocation` 的 `hasModifier` / `removeModifier`；改用 `addTransientModifier`、`hasModifier(AttributeModifier)`、`removeModifier(UUID)` 等 1.20.1 方法。
- 1.20.1 的 `Attributes` 常量类型是 `Attribute`，不是 `Holder<Attribute>`；`AttributeSupplier.Builder#add` 和 `EntityAttributeModificationEvent#add` 都接收 `Attribute`。
- `LivingEntity#getAttribute(Holder<Attribute>)` 在 1.20.1 不存在；使用 `Attribute` 类型。`getAttributeValue(Holder<Attribute>)` 仍存在，但统一用 `Attribute` 更不容易混。
- `Attributes.ENTITY_INTERACTION_RANGE` 和 `Attributes.STEP_HEIGHT` 在 1.20.1 不存在。攻击距离用模组自定义属性/逻辑补，RoyalRecruits 的跨格蓄力用 `Entity#setMaxUpStep` 或等价逻辑补。
- 自定义 `MobEffect`：注册表改成 `ForgeRegistries.MOB_EFFECTS`；`shouldApplyEffectTickThisTick` 改成 `isDurationEffectTick`；`MobEffect#addAttributeModifier` 的参数是 `(Attribute, String uuid, double, Operation)`，字符串必须是 UUID；`MobEffectInstance`、`getEffect`、`hasEffect` 接收 `MobEffect` 对象，注册对象要 `.get()`。
- 1.21 新增而 1.20.1 缺失的常量包括：`DamageTypeTags.BYPASSES_WOLF_ARMOR`、`DamageTypeTags.NO_KNOCKBACK`、`DamageTypeTags.PANIC_CAUSES`、`ParticleTypes.TRIAL_SPAWNER_DETECTED_PLAYER`、`SoundEvents.TRIAL_SPAWNER_SPAWN_MOB`。相关标签、粒子、音效要替换或删除。

## GeckoLib 4.9.6 → 4.8.6

- 1.21.1 的导入：
  - `software.bernie.geckolib.animation.*`
  - `software.bernie.geckolib.animatable.instance.*`
  - `software.bernie.geckolib.animatable.GeoAnimatable`
- 1.20.1 对应：
  - `software.bernie.geckolib.core.animation.*`
  - `software.bernie.geckolib.core.animatable.instance.*`
  - `software.bernie.geckolib.core.animatable.GeoAnimatable`
- `GeoModel`、`GeoEntityRenderer`、`GeoRenderLayer` 等类名和大部分方法名不变，但泛型边界里的可动画接口换包。
- `GeoEntityRenderer#actuallyRender` 的颜色参数不同：4.9.6 是末尾一个 `int colour`；4.8.x 是末尾四个 `float`（r/g/b/a）。`GeoEntityRendererMixin` 的方法描述符和 `self.actuallyRender(...)` 调用都要改。
- 4.8.x 的 `PlayState` 位于 `software.bernie.geckolib.core.object.PlayState`，不在 `core.animation`；`GeoEntity#stopTriggeredAnim` 在 4.8.x 中叫 `stopTriggeredAnimation(controllerName, animName)`。
- 4.8.x 的 `GeoRenderer#reRender`、`preRender`、`postRender`、`renderCubesOfBone` 等方法末尾颜色参数同样是四个 `float`。`ClashWitchRenderer`、`CrownTowerRenderer`、`ButterflyGlowLayer`、`PekkaGlowLayer` 已按此适配。
- `GeoEntityRenderer#actuallyRender` 在 4.8.x 有 `T` 和 `GeoAnimatable` 两个重载（第二个参数分别擦除为 `Entity` 与 `GeoAnimatable`）。`GeoEntityRendererMixin` 的 `@Inject` 直接写 `method = "actuallyRender"`，让 Mixin AP 根据回调参数解析到 `Entity` 重载并补全描述符；在当前 MixinGradle 0.7.38 下，直接写带 `Entity` 的完整描述符会给 AP 报“找不到目标方法”。
- `AnimationController#process`、`setAnimation`、`adjustTick` 以及 `animatable` / `tickOffset` 字段在 4.8.x 中保留，注入点仍可用，但具体描述符要重新核对。

## 渲染

- `ByteBufferBuilder` 和 `MultiBufferSource.immediate(ByteBufferBuilder)` 不存在。1.20.1 使用 `Tesselator.getInstance().getBuilder()` 和 `MultiBufferSource.immediate(BufferBuilder)`；多 `RenderType` 的 HUD 缓冲需要自定义 `BufferSource` 或按图层分别构建缓冲。
- `RenderLevelStageEvent#getPartialTick()` 在 1.20.1 返回 `float`，不是 `DeltaTracker`。
- `RenderLevelStageEvent` 没有 `getModelViewMatrix()`；`RenderSystem.getModelViewStack()` 在 1.20.1 返回 `PoseStack`，不是 `Matrix4fStack`。
- **HUD 的 AFTER_LEVEL 矩阵陷阱**：1.20.1 的 `GameRenderer.renderLevel` 传给 `RenderLevelStageEvent` 的 `getPoseStack()` 是**投影矩阵栈**（包含视野/眩晕等效果），不是世界视图矩阵。仅把该 `PoseStack` 设为 modelview 会乘上投影矩阵，HUD 完全不可见。1.21.1 的 `event.getModelViewMatrix()` 是世界视图旋转；1.20.1 没有这个 getter，需要重建。
- **1.20.1 的相机旋转不能照搬 1.21.1**：1.20.1 `Camera.rotation()` 使用 `rotationYXZ(-yaw, pitch, 0)`，与 1.21.1 的 `rotationYXZ(PI - yaw, -pitch, -roll)` 约定不同，`Camera.rotation().conjugate()` **不是** 1.20.1 GameRenderer 的世界视图；直接照搬会把 HUD 投影到相机后面。应在 `AFTER_LEVEL` 按 `GameRenderer.renderLevel` 的顺序从相机角度重建：`Z(roll) → X(pitch) → Y(yaw + 180)`，再设置到 `RenderSystem`；投影用 `event.getProjectionMatrix()` 设置（`backupProjectionMatrix` / `restoreProjectionMatrix` 恢复）。roll 可通过监听 `ViewportEvent.ComputeCameraAngles` 的最终值获得。
- **HUD 的 billboard 朝向**：1.21.1 的 `EntityRenderDispatcher.cameraOrientation()` 恰好等于视图旋转的逆，1.20.1 不能直接拿它与重建后的世界视图配对；应传入 `viewRotation.conjugate(new Quaternionf())`，否则血条/等级牌会侧对或背对相机。血条顶点仍使用实体位置减去相机位置的相机相对坐标。
- 顶点 API 仍是旧方法名：`vertex(...)`、`color(...)`、`uv(...)`、`overlayCoords(...)`、`uv2(...)`、`normal(...)`、`endVertex()`；没有 1.21 的 `addVertex(...)` / `setColor(...)` 链。
- **1.20.1 的关键区别**：`BufferVertexConsumer` 只接受**当前格式元素**的调用；调用顺序与 `VertexFormat` 元素顺序不一致时，该调用会被忽略并留下未填充的顶点，随后 `BufferBuilder.endVertex()` 抛 `IllegalStateException: Not filled all elements of the vertex`（在 HUD 里表现为 `Exception caught during firing event` 并崩溃）。不能直接照搬 1.21.1 代码的调用顺序。
  - `POSITION_TEX_COLOR`：Position → UV0 → Color。HUD 的 `HealthBarDraw.quad` 必须写 `vertex(...).uv(...).color(...)`，不能写 `color(...)` 再 `uv(...)`。
  - `POSITION_COLOR_TEX`：Position → Color → UV0。原版 `Font$BakedGlyph.render` 的写入顺序是 Position → Color → UV0 → UV2；给字形用的自定义 RenderType 必须是 `POSITION_COLOR_TEX`（多出来的 UV2 调用会被忽略），不能是 `POSITION_TEX_COLOR`。1.20.1 已新增 `MineClashRenderTypes.glyph(...)` 并使用 `GameRenderer::getPositionColorTexShader`，以保留自定义 HUD 字形路径。
  - `NEW_ENTITY`：Position → Color → UV0 → UV1(overlay) → UV2(lightmap) → Normal（+Padding）。`FrozenOverlay` 的调用顺序与该格式一致。
  - `POSITION_COLOR`：Position → Color；`Zap*` / `Shockwave` 等 VFX 的调用顺序匹配。`POSITION` 只写位置，`VolumetricVfxRenderer` 的 FBO 几何符合。
- 自定义 `VertexConsumer` 代理（如 `HealthBarRenderer.AlphaVertexConsumer`）必须实现 1.20.1 的全部抽象方法（`vertex(double...)`、`color(int...)`、`uv`、`overlayCoords`、`uv2`、`normal`、`endVertex`），不能只实现 1.21 的 `addVertex`/`set*`。
- `BufferBuilder.buildOrThrow()` 不存在，使用 `end()` 和 `BufferUploader.drawWithShader(...)`。
- `RenderSystem.renderThreadTesselator()` 在 Forge 47.4.20 中存在并返回 `Tesselator`，可用 `getBuilder()`；`Tesselator.getInstance()` 也可用。不要使用 1.21 的 `ByteBufferBuilder`。
- 公开的 `RenderType.create` 重载是 7 参数 `(String, VertexFormat, Mode, int, boolean, boolean, CompositeState)`；4/5 参数版本是包级私有，`MineClashRenderTypes` 已统一改用 7 参数重载。
- 自定义 `ShaderInstance`、`RenderType.create(...)`、`RenderStateShard` 的总体结构接近；`ShaderInstance` JSON 路径、顶点格式和 `RenderStateShard` 字段仍需编译与客户端实测。

## 网络

1.21.1 的 `CustomPacketPayload`/`StreamCodec`/`RegistryFriendlyByteBuf`/`ByteBufCodecs` 在 Forge 1.20.1 全部换成 `SimpleChannel`：

- 用 `NetworkRegistry.newSimpleChannel(...)` 创建频道和协议版本；
- 每条消息手写 `FriendlyByteBuf` 编解码，或实现 `IMessage`；
- 发送端用 `SimpleChannel#send` 和 `PacketDistributor.PLAYER.with(() -> player)` 等 1.20.1 写法；
- 处理器用 `ctx.get().enqueueWork(...)` 切回主线程并设置 `ctx.get().setPacketHandled(true)`；
- 客户端处理类保持 `Dist.CLIENT` 隔离，避免专用服务端加载客户端类。

数据定义同步、调试编辑器、特效网络包和 NBT/数据包同步都要逐条核对消息注册顺序和协议版本。

当前实现使用 `mineclash:main` 频道、协议版本 `1`，按 1.21.1 原顺序注册 8 条消息；payload record 手写 `encode` / `decode`，发送入口集中在 `CRPayloads`。

## 数据生成

- `net.neoforged.neoforge.data.event.GatherDataEvent` → `net.minecraftforge.data.event.GatherDataEvent`。
- `ExistingFileHelper` → `net.minecraftforge.common.data.ExistingFileHelper`。
- 模型生成器 → `net.minecraftforge.client.model.generators.*`。
- `GatherDataEvent` 在 MOD 总线；数据生成器类要加 `bus = Bus.MOD`。
- 1.21.1 生成的 `data/minecraft` 新标签如果引用了 1.20.1 不存在的 tag/注册项，要清理；模组自己的 `data/mineclash` 定义和 assets 可以复用。
- 1.20.1 的实体类型标签目录是 `data/<namespace>/tags/entity_types/`（复数），1.21.1 是 `entity_type`（单数）；回移后必须在本分支运行 `runData`。生成器会删除 1.21 的旧标签、生成 `entity_types` 目录，并移走 `data/neoforge` 下的文件。
- 本分支当前由 `runData` 生成标签、物品模型和 `sounds.json`；每次合并 `main` 的 `src/generated/resources` 后都要重新运行，不要把主分支的生成资源直接保留下来。
- `runData` 会实际加载模组和 Mixin，因此也能验证构造器注入、`@SubscribeEvent` 可见性和数据生成器注册；它不验证客户端渲染。

## 更新这份备忘

每次回移完成后，把新遇到的类名、事件语义变化和注入点补到这里。下一次合并时先读这份文件，能少走很多重复排查。
