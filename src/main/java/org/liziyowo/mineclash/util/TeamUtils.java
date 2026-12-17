package org.liziyowo.mineclash.util;

import org.liziyowo.mineclash.entity.ai.SquadRelations;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;

import java.util.List;

/**
 * 队伍关系查询，以及通过原版记分板为实体分配队伍的工具。
 */
public final class TeamUtils {

    private TeamUtils() {
    }

    public static boolean isInSameTeam(Entity entity1, Entity entity2) {
        if (entity1 == null || entity2 == null) return false;
        var team = entity1.getTeam();
        return (team != null && team.isAlliedTo(entity2.getTeam()))
                || SquadRelations.sameSide(entity1, entity2);
    }

    public static void addEntityToTeam(Entity entity, String team) {
        Scoreboard score = entity.level().getScoreboard();
        PlayerTeam scoreTeam = score.getPlayerTeam(team);
        if (scoreTeam == null) {
            scoreTeam = score.addPlayerTeam(team);
        }
        score.addPlayerToTeam(entity.getStringUUID(), scoreTeam);
    }

    public static void addEntityToTeam(Entity entity, Team team) {
        addEntityToTeam(entity, team.getName());
    }

    public static void addEntityToTeam(Entity entity, Entity team) {
        if (team.getTeam() != null) {
            addEntityToTeam(entity, team.getTeam());
        }
    }

    public static void addEntitiesToTeam(List<Entity> entities, Entity team) {
        for (Entity entity : entities) {
            addEntityToTeam(entity, team);
        }
    }
}
