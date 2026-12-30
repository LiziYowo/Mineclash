package org.liziyowo.mineclash.card;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Continuous targeting and formation packing. Both logical sides use the same block collision shapes. */
public final class CardPlacement {
    /** Legacy distance now used only for a ray that hits nothing. */
    public static final double CAST_RANGE = 12.0D;
    private static final double EPS = 1.0e-5;
    private static final double[] AIR_LEVELS = {1, .72, .43, .2, 0};
    private static final double[] NUDGE = {.19, .39, .64, 1, 1.5, 2.1};

    private CardPlacement() {}

    /** Trace in short sections up to the vanilla view horizon. Never request a new chunk to aim. */
    public static Vec3 aim(Entity caster, float partial) {
        Level level = caster.level();
        Vec3 eye = caster.getEyePosition(partial);
        Vec3 direction = caster.getViewVector(partial);
        Vec3 from = eye;
        Vec3 fallback = eye.add(direction.scale(CAST_RANGE));
        for (int i=1; i<=32; i++) {
            Vec3 to = eye.add(direction.scale(i*16.0));
            if (!loaded(level,from,to)) {
                // Keep the visible part of this last section near a chunk boundary.
                for (int j=1;j<=16;j++) {
                    Vec3 p = eye.add(direction.scale((i-1)*16.0+j));
                    if (!loaded(level,from,p)) break;
                    Vec3 hit = trace(level,caster,from,p);
                    if (hit!=null) return hit;
                    from=p;
                }
                break;
            }
            Vec3 hit = trace(level,caster,from,to);
            if (hit!=null) return hit;
            if (to.y < level.getMinBuildHeight() || to.y>level.getMaxBuildHeight()) break;
            from=to;
        }
        if (!level.hasChunkAt(BlockPos.containing(fallback))) fallback=from;
        Vec3 start=bound(level,fallback,.01,1);
        var ground=level.clip(new ClipContext(start,start.add(0,-32,0),ClipContext.Block.COLLIDER,
                ClipContext.Fluid.ANY,caster));
        return ground.getType()==HitResult.Type.MISS ? start : ground.getLocation();
    }

    private static boolean loaded(Level world,Vec3 from,Vec3 to) {
        var a=BlockPos.containing(from);
        var b=BlockPos.containing(to);
        return world.getWorldBorder().isWithinBounds(b)
                && world.hasChunksAt(Math.min(a.getX(),b.getX()),Math.min(a.getZ(),b.getZ()),
                                     Math.max(a.getX(),b.getX()),Math.max(a.getZ(),b.getZ()));
    }

    private static @Nullable Vec3 trace(Level world,Entity actor,Vec3 from,Vec3 to) {
        if (to.distanceToSqr(from)<1e-12) return null;
        var r=world.clip(new ClipContext(from,to,ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,actor));
        if (r.getType()==HitResult.Type.MISS) return null;
        var n=r.getDirection();
        return r.getLocation().add(n.getStepX()*EPS, n==Direction.DOWN?-EPS:0, n.getStepZ()*EPS);
    }

    /** Kept for add-ons that need the selected block, never used to snap an entity. */
    public static BlockPos findTarget(Level level,Entity caster) { return findTarget(level,caster,1); }
    public static BlockPos findTarget(Level level,Entity caster,float partial) {
        return BlockPos.containing(aim(caster,partial));
    }

    public static Vec3 horizontal(Vec3 center, float heading, LocalOffset local) {
        double a=Math.toRadians(heading), sin=Math.sin(a), cos=Math.cos(a);
        return center.add(-cos*local.x()-sin*local.z(),0,-sin*local.x()+cos*local.z());
    }

    public static Vec3 horizontal(BlockPos block,Entity caster,LocalOffset local) {
        return horizontal(Vec3.atBottomCenterOf(block),caster.getYRot(),local);
    }

    public static void place(LivingEntity unit,Vec3 anchor,float yaw,LocalOffset offset) {
        var point=ground(unit,anchor,horizontal(anchor,yaw,offset));
        unit.moveTo(point.x,point.y,point.z,yaw,0);
        unit.setYHeadRot(yaw);
        unit.setYBodyRot(yaw);
    }

    /** Old API for callers which only have a block. Hand casts always use the exact hit point. */
    public static boolean place(Level world,LivingEntity unit,Entity owner,BlockPos target,LocalOffset offset) {
        place(unit,Vec3.atBottomCenterOf(target),owner.getYRot(),offset);
        return true;
    }

    public static Vec3 ground(LivingEntity unit,Vec3 center,Vec3 preferred) {
        return seat(unit,center,preferred,false);
    }

    public static Vec3 air(LivingEntity unit,Vec3 center,Vec3 preferred) {
        return seat(unit,center,preferred,true);
    }

    private static Vec3 seat(LivingEntity unit, Vec3 center, Vec3 preferred, boolean flying) {
        Level world=unit.level();
        double half=unit.getBbWidth()*.5;
        double height=unit.getBbHeight();
        Vec3 anchor=bound(world,center,half,height);
        Vec3 wanted=bound(world,preferred,half,height);
        Vec3 result=trySeat(unit,anchor,wanted,flying);
        if (result!=null) return result;

        // Entity overlap is intentional. In a doorway the blocked wing can collapse onto
        // the middle without displacing the other ranks or rejecting an entire card.
        Vec3 middle=new Vec3(anchor.x,flying?wanted.y:anchor.y,anchor.z);
        if (wanted.x!=middle.x || wanted.z!=middle.z) {
            Vec3 inside=trySeat(unit,anchor,middle,flying);
            if (inside!=null) {
                double lo=0, hi=1;
                for(int i=0;i<5;i++) {
                    double t=(lo+hi)*.5;
                    var test=trySeat(unit,anchor,middle.lerp(wanted,t),flying);
                    if(test==null) hi=t;
                    else { lo=t; inside=test; }
                }
                return inside;
            }
        }

        // A wall hit is on its surface. Nudge just enough to clear the actual body.
        Vec3 adjusted=slide(unit,anchor);
        if (adjusted!=null) {
            var point=trySeat(unit,adjusted,adjusted.add(0,middle.y-anchor.y,0),flying);
            if (point!=null) return point;
        }
        for (double d:NUDGE) {
            for (int i=0;i<8;i++) {
                double a=i*Math.PI/4;
                Vec3 point=middle.add(d*Math.cos(a),0,d*Math.sin(a));
                // Don't push a formation across a wall when only vertical clearance is missing.
                if (!reachable(unit,anchor,point)) continue;
                Vec3 seat=trySeat(unit,anchor,point,flying);
                if (seat!=null)return seat;
            }
        }
        // Oversized units in a sealed or very low space can emerge above the obstruction.
        for (int i=0;i<8;i++) {
            Vec3 up=bound(world,anchor.add(0,i,0),half,height);
            if (clear(unit,up)) return up;
        }
        if(world.hasChunkAt(BlockPos.containing(anchor))) {
            int top=world.getHeight(Heightmap.Types.MOTION_BLOCKING,Mth.floor(anchor.x),Mth.floor(anchor.z));
            return bound(world,new Vec3(anchor.x,top,anchor.z),half,height);
        }
        return anchor;
    }

    private static Vec3 bound(Level w,Vec3 p,double half,double height) {
        var border=w.getWorldBorder();
        return new Vec3(Mth.clamp(p.x,border.getMinX()+half+EPS,border.getMaxX()-half-EPS),
                Mth.clamp(p.y,w.getMinBuildHeight()+EPS,w.getMaxBuildHeight()-height-EPS),
                Mth.clamp(p.z,border.getMinZ()+half+EPS,border.getMaxZ()-half-EPS));
    }

    private static boolean clear(LivingEntity unit,Vec3 position) {
        Level w=unit.level();
        AABB box=unit.getBoundingBox().move(position.subtract(unit.position())).deflate(EPS);
        if (box.minY<w.getMinBuildHeight() || box.maxY>w.getMaxBuildHeight()
                || !w.getWorldBorder().isWithinBounds(box)
                || !w.hasChunksAt(BlockPos.containing(box.minX,box.minY,box.minZ),
                                  BlockPos.containing(box.maxX,box.maxY,box.maxZ))) return false;
        // Players, mobs and other members of this card do not block placement.
        return !w.getBlockCollisions(unit,box).iterator().hasNext();
    }

    private static @Nullable Vec3 trySeat(LivingEntity unit,Vec3 center,Vec3 p,boolean flying) {
        Level level=unit.level();
        if (!level.hasChunkAt(BlockPos.containing(p))) return null;
        if (flying) {
            for (double f:AIR_LEVELS) {
                Vec3 at=new Vec3(p.x,center.y+(p.y-center.y)*f,p.z);
                if (clear(unit,at) && reachable(unit,center,at)) return at;
            }
            return null;
        }
        Vec3 feet=surface(level,unit,p);
        if (feet==null) {
            if (p.distanceToSqr(center)>EPS) return null;
            feet=p;
        }
        if (clear(unit,feet)) return reachable(unit,center,feet)?feet:null;
        // Step over an edge that clips the feet, including fractional slabs and snow.
        var box=unit.getBoundingBox().move(feet.subtract(unit.position())).deflate(EPS);
        double step=feet.y;
        for (var shape:level.getBlockCollisions(unit,box)) {
            double highest=shape.max(Direction.Axis.Y);
            if (highest-feet.y>1.01) return null;
            step=Math.max(step,highest);
        }
        Vec3 raised=new Vec3(feet.x,step,feet.z);
        return step>feet.y && clear(unit,raised) && reachable(unit,center,raised)?raised:null;
    }

    private static boolean reachable(LivingEntity unit,Vec3 a,Vec3 b) {
        if (a.distanceToSqr(b)<.04) return true;
        // A line across the formation prevents a wide rank spawning through a thin wall.
        double top=Math.max(a.y,b.y)+.2;
        Vec3 from=new Vec3(a.x,Math.min(top,a.y+1.08),a.z);
        Vec3 end=new Vec3(b.x,Math.min(top,b.y+1.08),b.z);
        return unit.level().clip(new ClipContext(from,end,ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,unit)).getType()==HitResult.Type.MISS;
    }

    private static @Nullable Vec3 surface(Level world,Entity actor,Vec3 point) {
        var hit=world.clip(new ClipContext(point.add(0,1.025,0),point.add(0,-4,0),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.ANY,actor));
        if(hit.getType()==HitResult.Type.MISS || hit.isInside())return null;
        return new Vec3(point.x,hit.getLocation().y,point.z);
    }

    private static @Nullable Vec3 slide(LivingEntity unit,Vec3 center) {
        AABB box=unit.getBoundingBox().move(center.subtract(unit.position())).deflate(EPS);
        Vec3 best=null;
        double distance=Double.MAX_VALUE;
        for(var shape:unit.level().getBlockCollisions(unit,box)) {
            AABB b=shape.bounds();
            Vec3[] offsets={new Vec3(b.minX-box.maxX-EPS,0,0),new Vec3(b.maxX-box.minX+EPS,0,0),
                    new Vec3(0,0,b.minZ-box.maxZ-EPS),new Vec3(0,0,b.maxZ-box.minZ+EPS)};
            // Never move an oversized body through a whole wall to find an empty cell.
            double radius=unit.getBbWidth()*.5+.04;
            for(Vec3 move:offsets) if (move.lengthSqr()<=radius*radius && move.lengthSqr()<distance && clear(unit,center.add(move))) {
                best=center.add(move);
                distance=move.lengthSqr();
            }
        }
        return best;
    }

    public static @Nullable Integer findPreviewFeetY(Level level, BlockPos target,Entity caster,LocalOffset offset) {
        var point=surface(level,caster,horizontal(target,caster,offset));
        return point==null?null:Mth.floor(point.y);
    }
}
