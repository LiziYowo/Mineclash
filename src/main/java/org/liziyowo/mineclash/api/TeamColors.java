// SPDX-License-Identifier: MIT
package org.liziyowo.mineclash.api;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Team;
import org.jetbrains.annotations.Nullable;
import org.liziyowo.mineclash.MineClash;

/**
 * RGB is unsigned sRGB without an alpha channel. Team membership always comes from
 * the scoreboard. Neither names nor colours determine allegiance.
 */
public final class TeamColors {
    public static final int UNASSIGNED = -2;
    public static final int COLORLESS = -1;
    private TeamColors() {}

    // Lazy: PlayerTeam and Mob can be transformed before mods finish loading.
    private static final class Owner {
        static final SpellLink.Colors PEER = SpellLink.colors();
    }

    /** When combined, one owner handles storage, tracking and rendering for both mods. */
    public static boolean shared() { return Owner.PEER != null; }

    public static String storageKey() {
        return shared() ? Owner.PEER.key() : "mineclash:team_rgb";
    }

    public interface Slot {
        int mineclashOverride();
        void mineclashOverride(int value);
    }

    public interface Tracked {
        int mineclashColor();
        void mineclashColor(int value);
        void mineclashSendColor();
        boolean mineclashFollow();
        void mineclashFollow(boolean enabled);
    }

    public static boolean valid(int rgb) { return (rgb & 0xff000000) == 0; }

    public static int override(PlayerTeam team) {
        return shared() ? Owner.PEER.override(team) : ((Slot) team).mineclashOverride();
    }

    /** Apply an explicit override to a live team on the server thread. */
    public static void set(PlayerTeam team, int rgb) {
        if (!valid(rgb)) throw new IllegalArgumentException("Expected 24-bit RGB");
        change(team, rgb);
    }

    public static void clear(PlayerTeam team) { change(team, COLORLESS); }

    private static void change(PlayerTeam team, int rgb) {
        if (!(team.getScoreboard() instanceof ServerScoreboard board)
                || board.getPlayerTeam(team.getName()) != team)
            throw new IllegalArgumentException("Expected a live server team");
        if (shared()) {
            Owner.PEER.change(team, rgb);
        } else if (override(team) != rgb) {
            ((Slot) team).mineclashOverride(rgb);
            board.onTeamChanged(team);
        }
    }

    public static int vanilla(@Nullable Team team) {
        if (team == null) return UNASSIGNED;
        var format = team.getColor();
        Integer rgb = format == null ? null : format.getColor();
        return rgb == null ? COLORLESS : rgb;
    }

    public static boolean supports(LivingEntity unit) {
        return unit instanceof Mob && BuiltInRegistries.ENTITY_TYPE.getKey(unit.getType())
                .getNamespace().equals(MineClash.MODID);
    }

    public static boolean tracks(LivingEntity unit) {
        return !shared() && supports(unit);
    }

    public static int resolve(LivingEntity unit) {
        if (unit.level().isClientSide) return synced(unit);
        if (shared()) return Owner.PEER.read(unit, false);
        PlayerTeam team = unit.getTeam();
        if (team == null) return UNASSIGNED;
        int override = override(team);
        return valid(override) ? override : vanilla(team);
    }

    /** Client renderers read entity metadata, including when joining an existing world. */
    public static int synced(LivingEntity unit) {
        if (!supports(unit)) return vanilla(unit.getTeam());
        return shared() ? Owner.PEER.read(unit, true) : ((Tracked) unit).mineclashColor();
    }

    public static void refresh(LivingEntity unit) {
        if (!(unit.level() instanceof ServerLevel level) || !supports(unit)) return;
        if (!level.getServer().isSameThread()) throw new IllegalStateException("Server thread required");
        if (shared()) {
            Owner.PEER.refresh(unit);
            return;
        }
        Tracked state = (Tracked) unit;
        int rgb = resolve(unit);
        if (state.mineclashColor() == rgb) return;
        state.mineclashColor(rgb);
        if (!level.isPositionEntityTicking(unit.blockPosition())) state.mineclashSendColor();
    }
}
