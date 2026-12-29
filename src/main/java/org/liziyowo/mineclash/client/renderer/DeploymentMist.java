package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.lwjgl.opengl.*;

import java.util.List;

/** Depth-tested silhouette pass, followed by a bounded world-space mist resolve. */
public final class DeploymentMist {
    private DeploymentMist() {}
    private static ShaderInstance meshShader, mistShader;
    private static TextureTarget mask;
    private static PreviewMesh geometry=new PreviewMesh();
    private static boolean gathering;
    private static final float[] clear=new float[4];

    public static void meshShader(ShaderInstance value){meshShader=value;}
    public static void mistShader(ShaderInstance value){mistShader=value;}
    public static boolean gathering(){return gathering;}
    public static void release(){
        if(mask!=null){mask.destroyBuffers();mask=null;}
        geometry=new PreviewMesh();
    }
    private static void capture(Minecraft mc,LivingEntity ghost,Vec3 eye,float delta,int index) {
        EntityRenderer<? super LivingEntity> renderer=mc.getEntityRenderDispatcher().getRenderer(ghost);
        ResourceLocation skin=renderer.getTextureLocation(ghost);
        geometry.begin(skin,index);
        var local=new PoseStack();
        Vec3 root=ghost.position().subtract(eye).add(renderer.getRenderOffset(ghost,delta));
        local.translate(root.x,root.y,root.z);
        renderer.render(ghost,ghost.getYRot(),delta,local,geometry,LightTexture.FULL_BRIGHT);
    }

    public static void draw(RenderLevelStageEvent event,List<LivingEntity> units,float time,boolean invalid) {
        var mc=Minecraft.getInstance();
        if (units.isEmpty() || meshShader==null || mistShader==null || gathering) return;
        var main=mc.getMainRenderTarget();
        int w=main.width,h=main.height;
        if (w<2 || h<2 || main.getDepthTextureId()<0)return;
        float delta=event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var eye=event.getCamera().getPosition();
        var clip=new Matrix4f(event.getProjectionMatrix()).mul(event.getModelViewMatrix());
        geometry.reset();
        gathering=true;
        try {
            for(int i=0;i<units.size();i++) capture(mc,units.get(i),eye,delta,i);
        }finally{gathering=false;}
        if (geometry.vertices()==0)return;

        // Limit the expensive fog samples to the projected deployment rectangle.
        float left=1,right=-1,bottom=1,top=-1;
        var v=new Vector4f();
        for(var unit:units) {
            var box=unit.getBoundingBox().inflate(Math.max(.85,unit.getBbWidth()*.93),.98,Math.max(.85,unit.getBbWidth()*.93)).move(-eye.x,-eye.y,-eye.z);
            for(int corner=0;corner<8;corner++){
                v.set((float)((corner&1)==0?box.minX:box.maxX),(float)((corner&2)==0?box.minY:box.maxY),
                        (float)((corner&4)==0?box.minZ:box.maxZ),1);
                clip.transform(v);
                if(v.w<.02f){left=bottom=-1;right=top=1;break;}
                float px=v.x/v.w,py=v.y/v.w;
                left=Math.min(left,px);right=Math.max(right,px);
                bottom=Math.min(bottom,py);top=Math.max(top,py);
            }
        }
        left=Math.max(-1,left-64f/w);right=Math.min(1,right+64f/w);
        bottom=Math.max(-1,bottom-72f/h);top=Math.min(1,top+88f/h);
        if(left>=right || bottom>=top)return;
        mc.renderBuffers().bufferSource().endBatch();
        var state=new VolumetricVfxRenderer.State();
        int func=GL11.glGetInteger(GL11.GL_DEPTH_FUNC);
        GL11.glGetFloatv(GL11.GL_COLOR_CLEAR_VALUE,clear);
        RenderSystem.activeTexture(GL13.GL_TEXTURE1);
        int unit1=GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            RenderSystem.activeTexture(GL13.GL_TEXTURE0);
            if (mask==null || mask.width!=w || mask.height!=h){
                if(mask!=null)mask.destroyBuffers();
                mask=new TextureTarget(w,h,true,Minecraft.ON_OSX);
                mask.setClearColor(0,0,0,0);
            }
            RenderSystem.depthMask(true);
            mask.clear(Minecraft.ON_OSX);
            mask.copyDepthFrom(main);
            mask.bindWrite(true);
            RenderSystem.enableDepthTest();
            RenderSystem.depthFunc(GL11.GL_LEQUAL);
            RenderSystem.disableCull();
            RenderSystem.disableBlend();
            geometry.submit(mc,meshShader,clip);

            main.bindWrite(true);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
            RenderSystem.disableCull();
            RenderSystem.setShader(()->mistShader);
            mistShader.setSampler("Mask",mask.getColorTextureId());
            mistShader.setSampler("ShapeDepth",mask.getDepthTextureId());
            mistShader.safeGetUniform("InverseClip").set(new Matrix4f(clip).invert());
            mistShader.safeGetUniform("Size").set((float)w,(float)h);
            mistShader.safeGetUniform("Origin").set((float)(eye.x%256),(float)(eye.y%256),(float)(eye.z%256));
            mistShader.safeGetUniform("Time").set(time);
            mistShader.safeGetUniform("Blocked").set(invalid?1f:0f);
            var b=RenderSystem.renderThreadTesselator().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION);
            b.addVertex(left,bottom,0);b.addVertex(right,bottom,0);b.addVertex(right,top,0);b.addVertex(left,top,0);
            BufferUploader.drawWithShader(b.buildOrThrow());
        } finally {
            main.bindWrite(false);
            RenderSystem.depthFunc(func);
            RenderSystem.clearColor(clear[0],clear[1],clear[2],clear[3]);
            RenderSystem.activeTexture(GL13.GL_TEXTURE1);
            RenderSystem.bindTexture(unit1);
            state.restore();
        }
    }
}
