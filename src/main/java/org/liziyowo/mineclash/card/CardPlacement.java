package org.liziyowo.mineclash.card;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * 卡牌落点、朝向与地面搜索的共享逻辑。服务端真正放置单位与客户端预览都使用这里，
 * 避免两边算出的阵型位置不一致。
 */
public final class CardPlacement {
    public static final double CAST_RANGE = 12.0D;
    public static final int FLOOR_SEARCH = 4;
    /** 优先留在原高度，其次向下一格、向上一格，依次扩大搜索。 */
    public static final int[] UNIT_FLOOR_OFFSETS = {0, -1, 1, -2, 2, -3, 3, -4, 4};

    private CardPlacement() {
    }

    /**
     * 服务端落点：从玩家视线寻找落点下面第一块坚实地面。
     */
    public static @Nullable BlockPos findTarget(Level level, Entity caster) {
        return findTarget(level, caster, caster.getEyePosition(), caster.getViewVector(1.0F));
    }

    /** 客户端预览用的插值视线版本。 */
    public static @Nullable BlockPos findTarget(Level level, Entity caster, float partialTick) {
        return findTarget(level, caster, caster.getEyePosition(partialTick), caster.getViewVector(partialTick));
    }

    private static @Nullable BlockPos findTarget(Level level, Entity caster, Vec3 eye, Vec3 view) {
        Vec3 end = eye.add(view.scale(CAST_RANGE));
        BlockHitResult hit = level.clip(new ClipContext(
                eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, caster));
        if (hit.getType() != HitResult.Type.BLOCK) return null;

        BlockPos start = hit.getBlockPos().relative(hit.getDirection());
        for (int drop = 0; drop <= FLOOR_SEARCH; drop++) {
            BlockPos pos = start.below(drop);
            if (!level.isInWorldBounds(pos)) return null;
            BlockState state = level.getBlockState(pos);
            if (state.getCollisionShape(level, pos).isEmpty()) continue;
            if (!state.isFaceSturdy(level, pos, Direction.UP)) return null;
            return pos.above();
        }
        return null;
    }

    /** 把局部坐标按施放者朝向旋转成世界坐标；Y 只是目标高度，供调用方继续找地面。 */
    public static Vec3 horizontal(BlockPos target, Entity caster, LocalOffset localOffset) {
        double yaw = Math.toRadians(caster.getYRot());
        double forwardX = -Math.sin(yaw);
        double forwardZ = Math.cos(yaw);
        double rightX = -Math.cos(yaw);
        double rightZ = -Math.sin(yaw);
        double x = target.getX() + 0.5D + rightX * localOffset.x() + forwardX * localOffset.z();
        double z = target.getZ() + 0.5D + rightZ * localOffset.x() + forwardZ * localOffset.z();
        return new Vec3(x, target.getY(), z);
    }

    /**
     * Resolve against the same real bounding box on both logical sides. The
     * preview passes an untracked client entity. No entity is added here.
     */
    public static boolean place(Level level,net.minecraft.world.entity.LivingEntity living,
                                Entity caster,BlockPos target,LocalOffset offset) {
        Vec3 pos=horizontal(target,caster,offset);
        for (int dy:UNIT_FLOOR_OFFSETS) {
            int feetY=target.getY()+dy;
            BlockPos floor=new BlockPos(Mth.floor(pos.x()),feetY-1,Mth.floor(pos.z()));
            if(!level.isInWorldBounds(floor) || !level.hasChunkAt(floor)
                    || !level.getBlockState(floor).isFaceSturdy(level,floor,Direction.UP)) continue;
            living.moveTo(pos.x(),feetY,pos.z(),caster.getYRot(),0);
            living.setYHeadRot(caster.getYRot());
            living.setYBodyRot(caster.getYRot());
            if (level.getWorldBorder().isWithinBounds(living.getBoundingBox()) && level.noCollision(living)) return true;
        }
        return false;
    }

    /**
     * 预览用的地面高度。和真正放置时使用相同的地面搜索顺序，但不检查实体碰撞，
     * 最终能否放下仍由服务端决定。
     */
    public static @Nullable Integer findPreviewFeetY(Level level, BlockPos target, Entity caster,
                                                     LocalOffset localOffset) {
        Vec3 pos = horizontal(target, caster, localOffset);
        for (int dy : UNIT_FLOOR_OFFSETS) {
            int feetY = target.getY() + dy;
            BlockPos floorPos = new BlockPos(Mth.floor(pos.x()), feetY - 1, Mth.floor(pos.z()));
            if (!level.isInWorldBounds(floorPos)) continue;
            if (!level.getBlockState(floorPos).isFaceSturdy(level, floorPos, Direction.UP)) continue;
            return feetY;
        }
        return null;
    }
}
