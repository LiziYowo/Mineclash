package org.liziyowo.mineclash.entity.ai;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import org.liziyowo.mineclash.CRLeveled;
import org.liziyowo.mineclash.api.TeamColors;
import org.liziyowo.mineclash.entity.mob.SkeletonServant;

import java.util.UUID;

/**
 * Keep a real scoreboard membership in addition to the combat controller.
 * A manual assignment (including /team leave) wins over all later automatic changes.
 * Never assign a player to a team or identify a team by a colour or name prefix.
 */
public final class SummonTeams {
    private static final String LEADER = "MineClashLeader";
    private static final String LAST = "MineClashInheritedTeam";
    private static final String MANUAL = "MineClashManualTeam";
    public static final String TEMPORARY = "mineclash:summon_team";

    private SummonTeams() {}

    public interface Group {
        boolean mineclashTemporary();
        void mineclashTemporary(boolean temporary);
    }

    /** Set on the actual team object. Reusing a deleted team's name cannot claim the new team. */
    private static void cleanup(ServerLevel world, String name) {
        if (name.isEmpty()) return;
        var board = world.getScoreboard();
        PlayerTeam team = board.getPlayerTeam(name);
        if (team != null && team.getPlayers().isEmpty() && ((Group) team).mineclashTemporary()) {
            board.removePlayerTeam(team);
        }
    }

    private static void independent(ServerLevel world, Mob leader) {
        // A lethal golem split runs after health reaches zero but before removal.
        // Both children still need the same group during this one synchronous spawn.
        if (leader.isRemoved() || leader.getTeam() != null
                || CRLeveled.controller(leader) != null || detached(leader)) return;
        CompoundTag data = leader.getPersistentData();
        if (data.hasUUID(LEADER) || manual(world, leader, data)) return;
        var board = world.getScoreboard();
        String id = "mc_" + leader.getStringUUID().replace("-", "").substring(0, 12);
        while (board.getPlayerTeam(id) != null) id = "mc_" + UUID.randomUUID().toString().substring(0, 12);
        var team = board.addPlayerTeam(id);
        ((Group) team).mineclashTemporary(true);
        data.putString(LAST, id);
        board.addPlayerToTeam(leader.getScoreboardName(), team);
    }

    /** Record the immediate summoner before an inherited card level is bound. */
    public static void link(Entity parent, Entity child) {
        if (!(parent.level() instanceof ServerLevel world) || parent == child || !(child instanceof Mob mob)
                || parent.level() != child.level()) return;
        if (parent instanceof Mob leader && TeamColors.supports(leader)) independent(world, leader);
        mob.getPersistentData().putUUID(LEADER, parent.getUUID());
        ((TeamColors.Tracked) mob).mineclashFollow(true);
        follow(world, mob, parent);
    }

    /** Handles both cards and the controller of a previously unloaded card. */
    public static void controller(LivingEntity unit, UUID owner) {
        if (!(unit instanceof Mob mob) || !TeamColors.supports(unit) || !(unit.level() instanceof ServerLevel world)) return;
        if (mob.getPersistentData().hasUUID(LEADER)) return;
        Player player = world.getServer().getPlayerList().getPlayer(owner);
        if (player != null) follow(world, mob, player);
    }

    public static boolean detached(Entity entity) {
        return entity instanceof Mob mob && TeamColors.supports(mob) && entity.getPersistentData().getBoolean(MANUAL);
    }

    private static boolean manual(ServerLevel world, Mob mob, CompoundTag data) {
        if (data.getBoolean(MANUAL)) return true;
        PlayerTeam current = mob.getTeam();
        String last = data.getString(LAST);
        if (current != null ? current.getName().equals(last)
                : last.isEmpty() || world.getScoreboard().getPlayerTeam(last) == null) return false;
        data.putBoolean(MANUAL, true);
        data.remove(LAST);
        cleanup(world, last);
        return true;
    }

    private static void follow(ServerLevel world, Mob mob, Entity leader) {
        CompoundTag data = mob.getPersistentData();
        if (manual(world, mob, data) || leader == mob) return;
        PlayerTeam wanted = leader.getTeam();
        String last = data.getString(LAST);
        if (mob.getTeam() == wanted && (wanted != null || last.isEmpty())) return;
        var board = world.getScoreboard();
        if (wanted == null) {
            board.removePlayerFromTeam(mob.getScoreboardName());
            data.remove(LAST);
        } else if (board.getPlayerTeam(wanted.getName()) == wanted) {
            data.putString(LAST, wanted.getName());
            board.addPlayerToTeam(mob.getScoreboardName(), wanted);
        }
        cleanup(world, last);
    }

    public static boolean hasLeader(CompoundTag tag) {
        return tag.hasUUID(LEADER);
    }

    /** When loading old towers, preserve the established direction of control. */
    public static void restoreTower(Mob tower, Mob troop) {
        if (!hasLeader(tower.getPersistentData()) && !hasLeader(troop.getPersistentData())) link(tower, troop);
    }

    /** Upgrades existing servants without changing explicit scoreboard entries. */
    public static void joined(Mob mob) {
        if (!(mob.level() instanceof ServerLevel)) return;
        // Do not create an empty NeoForgeData compound for unrelated vanilla mobs.
        if (!TeamColors.supports(mob) && !((TeamColors.Tracked) mob).mineclashFollow()) return;
        var data = mob.getPersistentData();
        if (mob instanceof SkeletonServant servant && servant.getOwnerUUID() != null && !data.hasUUID(LEADER)) {
            data.putUUID(LEADER, servant.getOwnerUUID());
        }
        ((TeamColors.Tracked) mob).mineclashFollow(data.hasUUID(LEADER));
        sync(mob);
    }

    public static void sync(Mob mob) {
        if (!(mob.level() instanceof ServerLevel world) || !mob.isAlive() || mob.isRemoved()) return;
        boolean linked = ((TeamColors.Tracked) mob).mineclashFollow();
        if (!linked && !TeamColors.supports(mob)) return;
        CompoundTag data = mob.getPersistentData();
        if (manual(world, mob, data)) return;
        if (linked) {
            Entity parent = world.getEntity(data.getUUID(LEADER));
            // A missing entity may be in an unloaded chunk. Preserve the previous team.
            if (parent != null && parent.isAlive()) {
                if (parent instanceof Mob leader && TeamColors.supports(leader)) independent(world, leader);
                follow(world, mob, parent);
            }
        } else if (CRLeveled.controller(mob) != null) {
            controller(mob, CRLeveled.controller(mob));
        }
    }

    /** Destroyed entities leave their own membership. Unloads and dimension changes keep it. */
    public static void removed(Mob mob) {
        if (!(mob.level() instanceof ServerLevel world) || mob.getRemovalReason() == null
                || !mob.getRemovalReason().shouldDestroy()) return;
        if (!TeamColors.supports(mob) && !((TeamColors.Tracked) mob).mineclashFollow()) return;
        String last = mob.getPersistentData().getString(LAST);
        PlayerTeam current = mob.getTeam();
        if (current != null && last.equals(current.getName())) {
            world.getScoreboard().removePlayerFromTeam(mob.getScoreboardName());
        }
        cleanup(world, last);
    }
}
