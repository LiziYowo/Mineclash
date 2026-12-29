package org.liziyowo.mineclash.card;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 一张卡牌的觉醒形态。
 *
 * <p>{@code cycles} 是打出多少次普通形态后，下一次出牌才能使用觉醒形态；
 * 觉醒形态打出后循环清零。{@code face} 和 {@code deploy} 缺省时沿用普通形态。</p>
 */
public record CardEvolution(
        int cycles,
        Optional<ResourceLocation> face,
        Optional<List<CardDeploymentGroup>> deploy
) {
    public static final int MAX_CYCLES = 16;

    public static final Codec<CardEvolution> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.intRange(1, MAX_CYCLES).fieldOf("cycles").forGetter(CardEvolution::cycles),
            ResourceLocation.CODEC.optionalFieldOf("face").forGetter(CardEvolution::face),
            CardDeploymentGroup.CODEC.listOf().optionalFieldOf("deploy").forGetter(CardEvolution::deploy)
    ).apply(instance, CardEvolution::new));

    public CardEvolution {
        Objects.requireNonNull(face, "face");
        Objects.requireNonNull(deploy, "deploy");
        if (cycles < 1 || cycles > MAX_CYCLES) {
            throw new IllegalArgumentException("Invalid Clash card evolution cycles: " + cycles);
        }
        if (deploy.isPresent()) {
            List<CardDeploymentGroup> groups = deploy.get();
            if (groups.isEmpty()) {
                throw new IllegalArgumentException("Clash card evolution deploy cannot be empty");
            }
            groups = List.copyOf(groups);
            CardDefinition.validateDeploymentGroups(groups);
            deploy = Optional.of(groups);
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(cycles);
        CardRarityDefinition.writeOptional(buf, face);
        buf.writeBoolean(deploy.isPresent());
        deploy.ifPresent(groups -> {
            buf.writeVarInt(groups.size());
            for (CardDeploymentGroup group : groups) {
                group.encode(buf);
            }
        });
    }

    public static CardEvolution decode(FriendlyByteBuf buf) {
        int cycles = buf.readVarInt();
        Optional<ResourceLocation> face = CardRarityDefinition.readOptional(buf);
        Optional<List<CardDeploymentGroup>> deploy = Optional.empty();
        if (buf.readBoolean()) {
            int count = buf.readVarInt();
            if (count <= 0 || count > CardDefinition.MAX_DEPLOYMENT_GROUPS) {
                throw new IllegalArgumentException("Invalid Clash card evolution deployment count: " + count);
            }
            List<CardDeploymentGroup> groups = new java.util.ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                groups.add(CardDeploymentGroup.decode(buf));
            }
            deploy = Optional.of(List.copyOf(groups));
        }
        return new CardEvolution(cycles, face, deploy);
    }
}
