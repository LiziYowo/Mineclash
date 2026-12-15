package org.liziyowo.mineclash.client.renderer;

import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/**
 * 一个待渲染的世界体积（照搬 royale-spells WitchVolume/WitchMagicRenderer 的 Volume 契约，配色改为可传入）。
 *
 * <p>{@link #pose} 是体积局部空间到 view-space 的矩阵；{@link #min}/{@link #max}/{@link #trail} 都在该局部空间。
 * {@link #distance} 实际保存距离平方。mode：0=飞行彗尾，1=命中爆裂，2=归魂，3=到达/回血，4=召唤，5=蓄力，6=萦绕升腾雾。</p>
 */
public record Volume(Matrix4f pose, Vec3 min, Vec3 max, Vec3[] trail, float mode, float time,
                     float phase, float strength, float radius, float scale, VolumetricVfxRenderer.VfxPalette palette, double distance) {

    public static final float MODE_FLIGHT = 0;
    public static final float MODE_EXPLOSION = 1;
    public static final float MODE_SOUL = 2;
    public static final float MODE_HEAL = 3;
    public static final float MODE_SUMMON = 4;
    public static final float MODE_CHARGE = 5;
    public static final float MODE_AURA = 6;
}
