// SPDX-License-Identifier: MIT
package org.liziyowo.mineclash;

import org.liziyowo.mineclash.api.TeamColors;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.TeamArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.world.scores.PlayerTeam;

import java.util.Locale;
import java.util.regex.Pattern;

/** /mineclash teamcolor set <team> #RRGGBB */
final class TeamColorCommand {
    private static final Pattern RGB = Pattern.compile("#[0-9A-Fa-f]{6}");

    static LiteralArgumentBuilder<CommandSourceStack> branch() {
        return Commands.literal("teamcolor").requires(source -> source.hasPermission(2))
                .then(Commands.literal("set").then(Commands.argument("team", TeamArgument.team())
                        .then(Commands.argument("rgb", StringArgumentType.greedyString()).executes(ctx -> {
                            String hex = StringArgumentType.getString(ctx, "rgb");
                            if (!RGB.matcher(hex).matches())
                                throw new SimpleCommandExceptionType(Component.literal("#RRGGBB")).create();
                            PlayerTeam team = TeamArgument.getTeam(ctx, "team");
                            TeamColors.set(team, Integer.parseInt(hex.substring(1),16));
                            return feedback(ctx, team);
                        }))))
                .then(Commands.literal("clear").then(Commands.argument("team", TeamArgument.team())
                        .executes(ctx -> {
                            PlayerTeam team = TeamArgument.getTeam(ctx, "team");
                            TeamColors.clear(team);
                            return feedback(ctx, team);
                        })))
                .then(Commands.literal("get").then(Commands.argument("team", TeamArgument.team())
                        .executes(ctx -> feedback(ctx, TeamArgument.getTeam(ctx, "team")))));
    }

    private static int feedback(CommandContext<CommandSourceStack> ctx, PlayerTeam team) {
        int custom = TeamColors.override(team);
        int value = TeamColors.valid(custom) ? custom : TeamColors.vanilla(team);
        String text = value < 0 ? "default" : String.format(Locale.ROOT, "#%06X", value);
        ctx.getSource().sendSuccess(() -> Component.literal(team.getName() + " " + text), false);
        return 1;
    }
}
