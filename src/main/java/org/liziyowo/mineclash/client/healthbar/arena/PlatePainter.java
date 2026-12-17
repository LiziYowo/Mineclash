package org.liziyowo.mineclash.client.healthbar.arena;

import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.renderer.MineClashRenderTypes;

/**
 * 图集绘制工具。tools/ArenaAtlas.java 中每个单元格为 64×64。
 * 第一至三行是蓝、红、可着色的徽章，第四、五行是十个自绘数字。
 * 血量变化时只裁剪矩形或调整顶点色，不创建动态纹理。
 */
final class PlatePainter {
    static final int WHITE = 0xFFFFFFFF;
    private static final float WIDTH = 512, HEIGHT = 320;
    private static final float SOLID_U = 480/WIDTH, SOLID_V = 32/HEIGHT;
    private final VertexConsumer vertices;
    private final Matrix4f pose;

    PlatePainter(HealthBarContext context) {
        this(context, false);
    }

    PlatePainter(HealthBarContext context, boolean silhouette) {
        vertices = context.buffer().getBuffer(silhouette
                ? MineClashRenderTypes.badgeSilhouette(MineClashRenderTypes.ARENA_ATLAS)
                : MineClashRenderTypes.ARENA_UI);
        pose = context.matrix();
    }

    static int row(int color) {
        return switch (color) {
            case 0xFF29BDFF -> 0;
            case 0xFFFF435E -> 1;
            default -> 2;
        };
    }

    /** 在图集单元中居中裁取 sw×sh 的区域，输出到指定矩形。 */
    void icon(int column, int row, float sw, float sh, float x, float y, float w, float h, int tint) {
        float u = column*64+32, v = row*64+32;
        quad(x-w/2, y-h/2, x+w/2, y+h/2, (u-sw/2)/WIDTH, (v-sh/2)/HEIGHT,
                (u+sw/2)/WIDTH, (v+sh/2)/HEIGHT, tint);
    }

    /** 分三片拉伸血槽，避免短条、长条有不同圆角。 */
    void track(int row, float l, float t, float r, float b) {
        float a = Math.min((b-t)*.4f,(r-l)*.5f);
        float v = (row*64+22)/HEIGHT;
        float end = v+20/HEIGHT;
        quad(l,t,l+a,b,392/WIDTH,v,400/WIDTH,end,WHITE);
        quad(l+a,t,r-a,b,400/WIDTH,v,432/WIDTH,end,WHITE);
        quad(r-a,t,r,b,432/WIDTH,v,440/WIDTH,end,WHITE);
    }

    private void quad(float l, float t, float r, float b, float u, float v, float u1, float v1, int color) {
        if (r<=l || b<=t) return;
        vertices.addVertex(pose,l,b,0).setUv(u,v1).setColor(color);
        vertices.addVertex(pose,r,b,0).setUv(u1,v1).setColor(color);
        vertices.addVertex(pose,r,t,0).setUv(u1,v).setColor(color);
        vertices.addVertex(pose,l,t,0).setUv(u,v).setColor(color);
    }

    void band(float left, float top, float right, float bottom, int color) {
        quad(left,top,right,bottom,SOLID_U,SOLID_V,SOLID_U,SOLID_V,color);
    }

    void glint(float x, float y, float size, int color) {
        spike(x, y, size*.21f, size, color);
        spike(x, y, size*.79f, size*.18f, color);
    }

    private void spike(float x, float y, float w, float h, int color) {
        vertices.addVertex(pose,x-w,y,0).setUv(SOLID_U,SOLID_V).setColor(color);
        vertices.addVertex(pose,x,y+h,0).setUv(SOLID_U,SOLID_V).setColor(color);
        vertices.addVertex(pose,x+w,y,0).setUv(SOLID_U,SOLID_V).setColor(color);
        vertices.addVertex(pose,x,y-h,0).setUv(SOLID_U,SOLID_V).setColor(color);
    }

    static int alpha(int color, float opacity) {
        return Math.round(Math.clamp(opacity, 0f, 1f) * 255) << 24 | color & 0xFFFFFF;
    }

    static int mix(int a, int b, float amount) {
        return net.minecraft.util.FastColor.ARGB32.lerp(amount, a, b);
    }
}
