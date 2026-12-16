package org.liziyowo.mineclash.util;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * 方块相关工具（目前用于破坏实体碰撞箱内的方块）。
 */
public final class BlockUtils {

    private BlockUtils() {
    }

    public static void breakBlocksInBoundingBox(Entity entity) {
        if (entity.level().isClientSide) {
            return;
        }
        if (!entity.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            return;
        }

        AABB box = entity.getBoundingBox();

        int minX = Mth.floor(box.minX);
        int minY = Mth.floor(box.minY);
        int minZ = Mth.floor(box.minZ);
        int maxX = Mth.floor(box.maxX);
        int maxY = Mth.floor(box.maxY);
        int maxZ = Mth.floor(box.maxZ);

        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    BlockState state = entity.level().getBlockState(pos);

                    if (!state.isAir() && state.getDestroySpeed(entity.level(), pos) >= 0 && !state.is(BlockTags.WITHER_IMMUNE)) {
                        entity.level().destroyBlock(pos, true, entity);
                    }
                }
            }
        }
    }
}
