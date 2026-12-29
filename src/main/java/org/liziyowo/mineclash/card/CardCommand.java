package org.liziyowo.mineclash.card;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

import java.util.Comparator;

/**
 * 测试与应急用的牌组命令。
 *
 * <pre>
 * /mineclash card deck set &lt;slot&gt; &lt;card&gt;
 * /mineclash card deck clear
 * /mineclash card deck reset
 * /mineclash card elixir set &lt;0-10&gt;
 * </pre>
 */
public final class CardCommand {
    private CardCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> branch() {
        return Commands.literal("card")
                .then(Commands.literal("deck")
                        .then(Commands.literal("set")
                                .then(Commands.argument("slot",
                                                IntegerArgumentType.integer(1, CardDeckRules.MAX_CARD_SLOTS))
                                        .then(Commands.argument("card", ResourceLocationArgument.id())
                                                .suggests((context, builder) -> {
                                                    CardDefinitions.activeCards().keySet().stream()
                                                            .sorted(Comparator.comparing(ResourceLocation::toString))
                                                            .forEach(id -> builder.suggest(id.toString()));
                                                    return builder.buildFuture();
                                                })
                                                .executes(CardCommand::setSlot))))
                        .then(Commands.literal("clear").executes(CardCommand::clear))
                        .then(Commands.literal("reset").executes(CardCommand::reset)))
                .then(Commands.literal("elixir")
                        .then(Commands.literal("set")
                                .then(Commands.argument("value",
                                                DoubleArgumentType.doubleArg(0.0D, CardCollection.ELIXIR_MAX))
                                        .executes(CardCommand::setElixir))));
    }

    private static int setSlot(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        int slot = IntegerArgumentType.getInteger(context, "slot") - 1;
        ResourceLocation cardId = ResourceLocationArgument.getId(context, "card");

        if (CardDefinitions.cardOrNull(cardId) == null) {
            context.getSource().sendFailure(
                    Component.translatable("command.mineclash.card.unknown", cardId.toString()));
            return 0;
        }
        if (!CardCollection.isUnlocked(player, cardId)) {
            context.getSource().sendFailure(
                    Component.translatable("command.mineclash.card.locked", cardId.toString()));
            return 0;
        }
        if (!CardCollection.setDeckSlot(player, slot, cardId)) {
            context.getSource().sendFailure(Component.translatable("command.mineclash.card.deck_rejected"));
            return 0;
        }
        context.getSource().sendSuccess(
                () -> Component.translatable("command.mineclash.card.deck_set", slot + 1, cardId.toString()), true);
        return 1;
    }

    private static int clear(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        CardCollection.clearDeck(player);
        context.getSource().sendSuccess(() -> Component.translatable("command.mineclash.card.deck_cleared"), true);
        return 1;
    }

    private static int reset(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        CardCollection.resetDeck(player);
        context.getSource().sendSuccess(() -> Component.translatable("command.mineclash.card.deck_reset"), true);
        return 1;
    }

    private static int setElixir(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        double value = DoubleArgumentType.getDouble(context, "value");
        CardCollection.setElixir(player, value);
        context.getSource().sendSuccess(
                () -> Component.translatable("command.mineclash.card.elixir_set", value), true);
        return 1;
    }
}
