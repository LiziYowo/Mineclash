package org.liziyowo.mineclash.api;

import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntToDoubleFunction;
import java.util.function.Predicate;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import org.liziyowo.mineclash.entity.ai.SummonOrders;
import org.liziyowo.mineclash.entity.mob.ClashMob;
import net.neoforged.fml.InterModComms;
import net.neoforged.fml.event.lifecycle.InterModEnqueueEvent;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.entity.ai.SummonTeams;

/**
 * 等级联动的唯一入口。两个模组各自可以独立加载。
 * 编译期依赖 MineClash 的模组可以直接调用 bind。可选联动通过 IMC 获取相同的函数。
 */
public final class CardLevelApi {
    public static final String CHANNEL = "mineclash:cards/v1";

    private CardLevelApi() {}

    /** 只在创建时调用。读档由实体自己恢复，不能在区块重载时重新补满血量。 */
    public static void bind(LivingEntity unit, int level, LevelMode mode, @Nullable UUID player) {
        if (unit.level().isClientSide || !(unit instanceof CRLeveled data)) return;
        data.setCrMode(mode);
        data.setCrLevel(level);
        data.setCrController(mode == LevelMode.CARD ? player : null);
        if (mode == LevelMode.CARD && player != null) SummonTeams.controller(unit, player);
    }

    /** 分别继承指挥者、阵营和等级。不能复制父实体的觉醒状态、当前血量或仇恨。 */
    public static void inherit(LivingEntity parent, LivingEntity child) {
        SummonTeams.link(parent, child);
        bind(child, CRLeveled.of(parent), CRLeveled.mode(parent), CRLeveled.controller(parent));
    }

    public static void advertise(InterModEnqueueEvent event) {
        String target = SpellLink.recipient();
        if (target != null) {
            InterModComms.sendTo(target, CHANNEL, () -> Map.of(
                    "scale", (IntToDoubleFunction) LevelScale::factor,
                    "bind", (BiConsumer<LivingEntity, CompoundTag>) CardLevelApi::accept,
                    "controller", (Function<Entity, UUID>) CRLeveled::controller,
                    "detached", (Predicate<Entity>) SummonTeams::detached,
                    // Selection must consider the same hard limits as the attack goal.
                    "combat/v1", Map.of(
                            "combatants", (Consumer<Predicate<LivingEntity>>) SummonOrders::partnerCombatants,
                            "canEngage", (BiPredicate<Mob, LivingEntity>) (unit, candidate) ->
                                    !(unit instanceof ClashMob) || SummonOrders.legal(unit, candidate)),
                    "stats", TroopStats.export(), "hand/v1", HandPartner.capabilities()));
        }
    }

    private static void accept(LivingEntity unit, CompoundTag request) {
        LevelMode mode = switch (request.getString("mode")) {
            case "card" -> LevelMode.CARD;
            case "external" -> LevelMode.EXTERNAL;
            case "evolved" -> LevelMode.EVOLVED;
            case "hero" -> LevelMode.HERO;
            default -> null;
        };
        if (mode == null || !request.contains("level", CompoundTag.TAG_INT)) return;
        bind(unit, request.getInt("level"), mode, request.hasUUID("player") ? request.getUUID("player") : null);
    }
}
