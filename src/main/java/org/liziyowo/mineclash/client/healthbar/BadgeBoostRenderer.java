package org.liziyowo.mineclash.client.healthbar;

import net.minecraft.client.renderer.ShaderInstance;

/**
 * 额外升级金边剪影着色器的持有者。
 */
public final class BadgeBoostRenderer {
    private static volatile ShaderInstance shader;

    private BadgeBoostRenderer() {
    }

    public static void setShader(ShaderInstance instance) {
        shader = instance;
    }

    public static ShaderInstance shader() {
        return shader;
    }
}
