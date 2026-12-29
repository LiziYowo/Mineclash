package org.liziyowo.mineclash.card;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 一张卡牌的定义。
 *
 * <p>定义文件位于 {@code data/<namespace>/clash_card/<id>.json}，卡牌 id 即文件 id。
 * {@code unit} 必填，是单单位卡牌的默认实体，也是旧格式的兼容字段；{@code deploy} 可选，
 * 用来描述一次释放实际生成的单位组、数量、组合与阵型。提供 {@code deploy} 时以数组内容为准；
 * 缺省时只生成一个 {@code unit} 在落点。{@code rarity} 引用 {@code clash_rarity} 定义，
 * 卡牌等级上限由该稀有度决定。{@code elixir_cost} 是圣水消耗（0-10，缺省 1），
 * {@code cooldown} 是释放后的冷却时间（单位 tick，缺省 20）。
 * {@code deploy_time} 是部署时间（单位 tick，缺省 20，即皇室战争常规单位的 1 秒），
 * 部署期间单位已经出现在场上且可以被攻击，但不会移动或攻击。
 * {@code deploy_sound} 是放置卡牌时播放的音效事件；缺省使用通用音效。
 * {@code face} 是卡面贴图，每个卡牌各自提供。
 * {@code evolution} 可选，描述觉醒形态的循环次数、卡面和部署组覆盖。</p>
 */
public record CardDefinition(
        ResourceLocation unit,
        ResourceLocation rarity,
        Optional<ResourceLocation> face,
        int elixirCost,
        int cooldownTicks,
        int deployTicks,
        Optional<ResourceLocation> deploySound,
        List<CardDeploymentGroup> deployment,
        Optional<CardEvolution> evolution
) {
    public static final int DEFAULT_ELIXIR_COST = 1;
    public static final int DEFAULT_COOLDOWN_TICKS = 20;
    public static final int MAX_COOLDOWN_TICKS = 20 * 60 * 60;
    public static final int DEFAULT_DEPLOY_TICKS = 20;
    public static final int MAX_DEPLOY_TICKS = 20 * 60;
    public static final ResourceLocation DEFAULT_DEPLOY_SOUND =
            ResourceLocation.withDefaultNamespace("entity.enderman.teleport");
    public static final int MAX_DEPLOYMENT_GROUPS = 64;

    public static final Codec<CardDefinition> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ResourceLocation.CODEC.fieldOf("unit").forGetter(CardDefinition::unit),
            ResourceLocation.CODEC.fieldOf("rarity").forGetter(CardDefinition::rarity),
            ResourceLocation.CODEC.optionalFieldOf("face").forGetter(CardDefinition::face),
            Codec.intRange(0, CardCollection.ELIXIR_MAX)
                    .optionalFieldOf("elixir_cost", DEFAULT_ELIXIR_COST).forGetter(CardDefinition::elixirCost),
            Codec.intRange(0, MAX_COOLDOWN_TICKS)
                    .optionalFieldOf("cooldown", DEFAULT_COOLDOWN_TICKS).forGetter(CardDefinition::cooldownTicks),
            Codec.intRange(0, MAX_DEPLOY_TICKS)
                    .optionalFieldOf("deploy_time", DEFAULT_DEPLOY_TICKS).forGetter(CardDefinition::deployTicks),
            ResourceLocation.CODEC.optionalFieldOf("deploy_sound").forGetter(CardDefinition::deploySound),
            CardDeploymentGroup.CODEC.listOf().optionalFieldOf("deploy", List.of())
                    .forGetter(CardDefinition::deployment),
            CardEvolution.CODEC.optionalFieldOf("evolution").forGetter(CardDefinition::evolution)
    ).apply(instance, CardDefinition::new));

    public CardDefinition {
        Objects.requireNonNull(unit, "unit");
        Objects.requireNonNull(rarity, "rarity");
        Objects.requireNonNull(face, "face");
        Objects.requireNonNull(deploySound, "deploySound");
        Objects.requireNonNull(deployment, "deployment");
        Objects.requireNonNull(evolution, "evolution");
        if (elixirCost < 0 || elixirCost > CardCollection.ELIXIR_MAX) {
            throw new IllegalArgumentException("Invalid Clash card elixir_cost: " + elixirCost);
        }
        if (cooldownTicks < 0 || cooldownTicks > MAX_COOLDOWN_TICKS) {
            throw new IllegalArgumentException("Invalid Clash card cooldown: " + cooldownTicks);
        }
        if (deployTicks < 0 || deployTicks > MAX_DEPLOY_TICKS) {
            throw new IllegalArgumentException("Invalid Clash card deploy_time: " + deployTicks);
        }
        if (deployment.isEmpty()) {
            deployment = List.of(CardDeploymentGroup.single(unit));
        } else {
            deployment = List.copyOf(deployment);
            validateDeploymentGroups(deployment);
        }
        if (deployment.size() > MAX_DEPLOYMENT_GROUPS) {
            throw new IllegalArgumentException("Too many Clash card deployment groups: " + deployment.size());
        }
    }

    public CardDefinition withRarity(ResourceLocation newRarity) {
        return new CardDefinition(unit, newRarity, face, elixirCost, cooldownTicks, deployTicks, deploySound,
                deployment, evolution);
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeResourceLocation(unit);
        buf.writeResourceLocation(rarity);
        CardRarityDefinition.writeOptional(buf, face);
        buf.writeVarInt(elixirCost);
        buf.writeVarInt(cooldownTicks);
        buf.writeVarInt(deployTicks);
        CardRarityDefinition.writeOptional(buf, deploySound);
        buf.writeVarInt(deployment.size());
        for (CardDeploymentGroup group : deployment) {
            group.encode(buf);
        }
        buf.writeBoolean(evolution.isPresent());
        evolution.ifPresent(value -> value.encode(buf));
    }

    public static CardDefinition decode(FriendlyByteBuf buf) {
        ResourceLocation unit = buf.readResourceLocation();
        ResourceLocation rarity = buf.readResourceLocation();
        Optional<ResourceLocation> face = CardRarityDefinition.readOptional(buf);
        int elixirCost = buf.readVarInt();
        int cooldownTicks = buf.readVarInt();
        int deployTicks = buf.readVarInt();
        Optional<ResourceLocation> deploySound = CardRarityDefinition.readOptional(buf);
        int deploymentCount = buf.readVarInt();
        if (deploymentCount < 0 || deploymentCount > MAX_DEPLOYMENT_GROUPS) {
            throw new IllegalArgumentException("Invalid Clash card deployment group count: " + deploymentCount);
        }
        List<CardDeploymentGroup> deployment = new ArrayList<>(deploymentCount);
        for (int i = 0; i < deploymentCount; i++) {
            deployment.add(CardDeploymentGroup.decode(buf));
        }
        Optional<CardEvolution> evolution = buf.readBoolean()
                ? Optional.of(CardEvolution.decode(buf))
                : Optional.empty();
        return new CardDefinition(unit, rarity, face, elixirCost, cooldownTicks, deployTicks, deploySound,
                deployment, evolution);
    }

    /** 校验部署组数量与 leader_group 引用；供本体和觉醒形态共用。 */
    static void validateDeploymentGroups(List<CardDeploymentGroup> deployment) {
        if (deployment.size() > MAX_DEPLOYMENT_GROUPS) {
            throw new IllegalArgumentException("Too many Clash card deployment groups: " + deployment.size());
        }
        for (int index = 0; index < deployment.size(); index++) {
            CardDeploymentGroup group = deployment.get(index);
            int leader = group.leaderGroup();
            if (leader < 0) continue;
            if (leader == index || leader >= deployment.size()) {
                throw new IllegalArgumentException("Invalid Clash card leader_group "
                        + leader + " for deployment group " + index);
            }
            CardDeploymentGroup leaderGroup = deployment.get(leader);
            if (leaderGroup.leaderGroup() != -1) {
                throw new IllegalArgumentException("Clash card leader group " + leader
                        + " cannot itself have a leader_group");
            }
            if (leaderGroup.count() != 1) {
                throw new IllegalArgumentException("Clash card leader group " + leader
                        + " must contain exactly one unit, got " + leaderGroup.count());
            }
        }
    }
}
