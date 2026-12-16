package org.liziyowo.mineclash.client.healthbar;

/**
 * 血条渲染层。新增底纹、掉血缓冲、护盾、分段线、进化标记、充能条等表现时，
 * 只需新增实现并加入对应的阶段列表。
 */
@FunctionalInterface
public interface HealthBarLayer {
    void render(HealthBarContext context);
}
