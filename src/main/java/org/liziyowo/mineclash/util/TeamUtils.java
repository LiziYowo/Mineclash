package org.liziyowo.mineclash.util;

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
        return entity1.getTeam() != null && entity1.getTeam().isAlliedTo(entity2.getTeam());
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
