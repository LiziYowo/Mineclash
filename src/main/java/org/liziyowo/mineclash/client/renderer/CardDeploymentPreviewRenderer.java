package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.liziyowo.mineclash.api.HandPartner;
import org.liziyowo.mineclash.card.*;
import org.liziyowo.mineclash.client.card.ClientCardState;
import org.liziyowo.mineclash.unit.ClashUnit;

import java.util.ArrayList;
import java.util.List;

/** Owner-local preview. Never insert these render-only entities into the world. */
public final class CardDeploymentPreviewRenderer {
    private CardDeploymentPreviewRenderer() {}
    private static ClientLevel ownerLevel;
    private static CardDefinition source;
    private static boolean evolved;
    private static ResourceLocation rejected;
    private static final List<LivingEntity> models=new ArrayList<>();
    private static final List<LocalOffset> offsets=new ArrayList<>();
    private static long checkedAt=-1;
    private static boolean valid;
    private static boolean visible;
    private static int checkedYaw;
    private static BlockPos lastBlock;
    private static Vec3 lastAim;
    private static final List<Vec3> footprints=new ArrayList<>();

    public static void clear(){
        models.clear();
        offsets.clear();
        footprints.clear();
        ownerLevel=null;
        source=null;
        rejected=null;
        checkedAt=-1;
        lastBlock=null;
        lastAim=null;
        visible=false;
    }

    private static boolean construct(ClientLevel level,CardPlay play){
        if(ownerLevel==level && source==play.shown() && evolved==play.evolved())
            return rejected==null&&!models.isEmpty();
        clear();
        ownerLevel=level;
        source=play.shown();
        evolved=play.evolved();
        for (CardDeploymentGroup group:play.groups()){
            EntityType<?> kind=BuiltInRegistries.ENTITY_TYPE.getOptional(group.unit()).orElse(null);
            if (kind==null)return reject(play);
            for (var offset:group.localPositions()){
                var copy=kind.create(level);
                if (!(copy instanceof LivingEntity model))return reject(play);
                model.setSilent(true);
                model.setNoGravity(true);
                var unit=ClashUnit.of(model);
                if (unit!=null)unit.setEvolved(evolved);
                offsets.add(offset);
                models.add(model);
            }
        }
        return !models.isEmpty();
    }
    private static boolean reject(CardPlay play){
        rejected=play.face();
        models.clear();
        offsets.clear();
        visible=false;
        return false;
    }

    /** Exposed for render inspection. No gameplay state, world edits or network packets. */
    public static List<Vec3> positions(){
        return visible?models.stream().map(LivingEntity::position).toList():List.of();
    }

    private static void update(Player player,BlockPos target,Vec3 aim,HandPartner.Entry external){
        int heading=Float.floatToIntBits(player.getYRot());
        long now=player.level().getGameTime();
        if (checkedAt==now && checkedYaw==heading && target.equals(lastBlock)
                && (external==null || aim.distanceToSqr(lastAim)<.000001))return;
        checkedAt=now;
        checkedYaw=heading;
        lastBlock=target;
        lastAim=aim;
        valid=true;
        if(external!=null){
            var points=external.locate().apply(player,models);
            valid=points.size()==models.size();
            if (valid) for(int i=0;i<models.size();i++) models.get(i).setPos(points.get(i));
        }else{
            for(int i=0;i<models.size();i++) {
                var unit=models.get(i);
                if(!CardPlacement.place(player.level(),unit,player,target,offsets.get(i))) {
                    valid=false;
                    break;
                }
            }
        }
        footprints.clear();
        if (!valid) return;
        for (var body:models){
            // Winged units can be above the player's viewport while aiming down. Leave a
            // soft pool of light directly under each one without moving the actual ghost.
            if(body.getY()>aim.y+.65) {
                Vec3 foot=body.position().add(0,.02,0);
                var ground=player.level().clip(new ClipContext(foot,foot.add(0,-9,0),
                        ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,player));
                if (ground.getType()==HitResult.Type.BLOCK && foot.y-ground.getLocation().y>.57)
                    footprints.add(ground.getLocation().add(0,.027,0));
            }
            body.tickCount=80+(int)(now%24000);
            body.setYHeadRot(player.getYRot());body.yHeadRotO=body.yHeadRot;
            body.setYBodyRot(player.getYRot());body.yBodyRotO=body.yBodyRot;
            body.setYRot(player.getYRot());body.yRotO=body.getYRot();
            body.setXRot(0);body.xRotO=0;
            body.xo=body.getX();body.yo=body.getY();body.zo=body.getZ();
            body.xOld=body.getX();body.yOld=body.getY();body.zOld=body.getZ();
        }
    }

    public static void render(RenderLevelStageEvent event){
        Minecraft mc=Minecraft.getInstance();
        var player=mc.player;var level=mc.level;
        visible=false;
        if(!ClientCardState.isActive() || player==null || level==null || mc.screen!=null
                || !player.isAlive() || player.isSpectator()){
            if (ownerLevel!=null)clear();
            return;
        }
        var play=ClientCardState.play(ClientCardState.selectedSlot());
        if(play==null || play.skill() || ClientCardState.waitForAim()) return;
        var other=HandPartner.card(play.face());
        float partial=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float time=((level.getGameTime()%24000)+partial)*.05f;
        BlockPos target;
        Vec3 aim;
        if(other==null){
            target=CardPlacement.findTarget(level,player);
            if(target==null)return;
            aim=Vec3.atBottomCenterOf(target);
        }else{
            aim=other.aim().apply(player);
            target=BlockPos.containing(aim);
        }
        if(aim.distanceToSqr(event.getCamera().getPosition())>64*64)return;
        if(other!=null && other.spell()){
            double radius=Math.max(.46,play.evolved()?other.evolvedRadius():other.radius());
            if(other.run()>0) swath(event,aim,radius,other.run(),time,player);
            else if(!other.projects() || play.face().getPath().equals("graveyard") || play.face().getPath().equals("royal_delivery"))
                spell(event,aim,radius,time);
            if(!other.projects())return;
        }
        if (rejected!=null && rejected.equals(play.face()) && source==play.shown() && ownerLevel==level)return;
        try {
            if(!construct(level,play))return;
            update(player,target,aim,other);
            if(!valid)return; // an incomplete formation cannot be deployed
            visible=true;
            if(!footprints.isEmpty()) footprints(event,time);
            DeploymentMist.draw(event,models,time,false);
        } catch (RuntimeException | LinkageError problem) {
            LogUtils.getLogger().warn("Cannot preview card {}, other cards remain available",play.face(),problem);
            reject(play);
        }
    }

    private static void footprints(RenderLevelStageEvent event,float t) {
        var batch=Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out=batch.getBuffer(MineClashRenderTypes.CARD_DEPLOY_PREVIEW);
        var eye=event.getCamera().getPosition();
        var m=new Matrix4f();
        for(int i=0;i<footprints.size();i++) {
            Vec3 p=footprints.get(i).subtract(eye);
            m.set(event.getModelViewMatrix()).translate((float)p.x,(float)p.y,(float)p.z);
            float pulse=.74f+.22f*Mth.sin(t*3+i*2.74f);
            double r=.32+.08*pulse;
            for(int j=0;j<16;j++) {
                double a=j*Math.PI/8,b=(j+1)*Math.PI/8;
                double ra=r*(1+.1*Math.sin(3*a+t*3)),rb=r*(1+.1*Math.sin(3*b+t*3));
                arc(out,m,a,0,.67f*pulse); arc(out,m,a,ra*.55,.31f*pulse);
                arc(out,m,b,rb*.55,.31f*pulse); arc(out,m,b,0,.67f*pulse);
                arc(out,m,a,ra*.55,.31f*pulse); arc(out,m,a,ra,0);
                arc(out,m,b,rb,0); arc(out,m,b,rb*.55,.31f*pulse);
            }
        }
        batch.endBatch(MineClashRenderTypes.CARD_DEPLOY_PREVIEW);
    }

    private static void swath(RenderLevelStageEvent event,Vec3 end,double radius,double range,float t,Player player) {
        var batch=Minecraft.getInstance().renderBuffers().bufferSource();
        VertexConsumer out=batch.getBuffer(MineClashRenderTypes.CARD_DEPLOY_PREVIEW);
        Vec3 d=player.getViewVector(1).multiply(1,0,1).normalize();
        Vec3 cross=new Vec3(-d.z,0,d.x);
        Vec3 pos=end.subtract(event.getCamera().getPosition()).add(0,.043,0);
        var m=new Matrix4f(event.getModelViewMatrix()).translate((float)pos.x,(float)pos.y,(float)pos.z);
        int steps=(int)Math.ceil(range*3.2);
        for (int side=-1;side<=1;side+=2) {
            for (int j=0;j<steps;j++) {
                float alpha=.54f+.21f*Mth.sin((float)(j*.68+t*3));
                Vec3 a=cross.scale(side*radius).subtract(d.scale(range*j/steps));
                Vec3 b=a.subtract(d.scale(range*.68/steps));
                Vec3 s=cross.scale(.052);
                strip(out,m,a,alpha); strip(out,m,a.add(s),alpha);
                strip(out,m,b.add(s),alpha); strip(out,m,b,alpha);
            }
        }
        batch.endBatch(MineClashRenderTypes.CARD_DEPLOY_PREVIEW);
    }

    private static void strip(VertexConsumer v,Matrix4f m,Vec3 p,float opacity) {
        v.addVertex(m,(float)p.x,(float)p.y,(float)p.z).setColor(.92f,.976f,1f,opacity);
    }

    private static void spell(RenderLevelStageEvent event,Vec3 at,double radius,float time){
        var mesh=Minecraft.getInstance().renderBuffers().bufferSource();
        var vertices=mesh.getBuffer(MineClashRenderTypes.CARD_DEPLOY_PREVIEW);
        var pos=at.subtract(event.getCamera().getPosition());
        PoseStack pose=new PoseStack();
        pose.mulPose(event.getModelViewMatrix());
        pose.translate(pos.x,pos.y+.045,pos.z);
        var m=pose.last().pose();
        int steps=Mth.clamp((int)(radius*17),20,96);
        for(int j=0;j<steps;j++){
            double lo=2*Math.PI*j/steps,hi=2*Math.PI*(j+.76)/steps;
            float alpha=.56f+.19f*Mth.sin((float)lo*3-time*2.45f);
            arc(vertices,m,lo,radius-.032,alpha);arc(vertices,m,lo,radius+.032,alpha);
            arc(vertices,m,hi,radius+.032,alpha);arc(vertices,m,hi,radius-.032,alpha);
        }
        mesh.endBatch(MineClashRenderTypes.CARD_DEPLOY_PREVIEW);
    }
    private static void arc(VertexConsumer v,Matrix4f mat,double a,double r,float opacity){
        v.addVertex(mat,(float)(Math.cos(a)*r),0,(float)(Math.sin(a)*r)).setColor(.92f,.976f,1f,opacity);
    }
}
