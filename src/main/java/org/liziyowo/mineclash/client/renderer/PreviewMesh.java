package org.liziyowo.mineclash.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.resources.ResourceLocation;
import org.liziyowo.mineclash.mixins.CompositeStateAccessor;
import org.liziyowo.mineclash.mixins.RenderTypeStateAccessor;
import org.liziyowo.mineclash.mixins.TextureStateAccessor;
import org.joml.Matrix4f;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Collect transformed vertices from the entity's normal renderer. Positions,
 * normals and cutout UVs are retained. No render layers are submitted to the
 * world buffer and no tint, shadow, team label or outline is attached.
 */
final class PreviewMesh implements MultiBufferSource {
    private final Map<ResourceLocation, Part> parts=new LinkedHashMap<>();
    private final Part ignored=new Part(true);
    private ResourceLocation fallback;
    private int stamp;
    private static final int LIMIT=260_000;

    void begin(ResourceLocation base,int index){
        fallback=base;
        stamp=1+Math.floorMod(index*107,253);
    }
    void reset(){
        if(parts.size()>48) parts.clear();
        for (Part p:parts.values())p.size=0;
    }
    int vertices(){
        int n=0;
        for (Part p:parts.values())n+=p.size/6;
        return n;
    }
    @Override public VertexConsumer getBuffer(RenderType layer) {
        if(layer.mode()!= VertexFormat.Mode.QUADS)return ignored;
        ResourceLocation id=fallback;
        if(layer instanceof RenderTypeStateAccessor source
                && (Object)source.mineclash$getState() instanceof CompositeStateAccessor state
                && state.mineclash$getTextureState() instanceof TextureStateAccessor selected) {
            id=selected.mineclash$getTexture().orElse(fallback);
        }
        if(id==null)return ignored;
        Part part=parts.computeIfAbsent(id,x->new Part(false));
        part.stamp=stamp;
        return part;
    }

    void submit(Minecraft mc, ShaderInstance program, Matrix4f transform) {
        RenderSystem.setShader(()->program);
        program.safeGetUniform("Clip").set(transform);
        for (var layer:parts.entrySet()) {
            var part=layer.getValue();
            int end=(part.size/24)*24;
            if(end==0)continue;
            program.setSampler("Surface",mc.getTextureManager().getTexture(layer.getKey()).getId());
            var writer=RenderSystem.renderThreadTesselator().begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_TEX_COLOR);
            float[] x=part.data;
            for(int i=0;i<end;i+=6){
                writer.addVertex(x[i],x[i+1],x[i+2]).setUv(x[i+3],x[i+4]).setColor(Float.floatToRawIntBits(x[i+5]));
            }
            BufferUploader.drawWithShader(writer.buildOrThrow());
        }
    }
    private static final class Part implements VertexConsumer {
        final boolean ignore;
        float[] data=new float[6*256];
        int size,stamp;
        boolean skip;
        Part(boolean disabled){ignore=disabled;}
        private static int encode(float v){return Math.min(255,Math.max(0,Math.round((v+1)*127.5f)));}
        @Override public VertexConsumer addVertex(float x,float y,float z){
            skip=ignore || size>=LIMIT*6;
            if(skip)return this;
            if(size+6>data.length)data=Arrays.copyOf(data,data.length*2);
            data[size]=x;data[size+1]=y;data[size+2]=z;data[size+3]=data[size+4]=0;
            data[size+5]=Float.intBitsToFloat((stamp<<24)|0x80ff80);
            size+=6;
            return this;
        }
        @Override public VertexConsumer setNormal(float x,float y,float z){
            if(size>0 && !skip)data[size-1]=Float.intBitsToFloat((stamp<<24)|(encode(x)<<16)|(encode(y)<<8)|encode(z));
            return this;
        }
        @Override public VertexConsumer setUv(float u,float v) {
            if(size>0 && !skip){data[size-3]=u;data[size-2]=v;}
            return this;
        }
        @Override public VertexConsumer setColor(int r,int g,int b,int a){return this;}
        @Override public VertexConsumer setUv1(int u,int v){return this;}
        @Override public VertexConsumer setUv2(int u,int v){return this;}
    }
}
