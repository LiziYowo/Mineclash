package org.liziyowo.mineclash.client.healthbar.arena;

import org.liziyowo.mineclash.client.healthbar.BadgeBoostRenderer;
import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;

/** 牌体用队色，金边代表觉醒，金冠代表英雄。护盾破碎时切回相应的常态牌。 */
public final class ArenaBadgeLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        var layout = context.layout();
        if (!layout.arenaBadge() || !layout.showBadge()) return;
        var style = context.badgeStyle();
        var box = layout.badge();
        int row = PlatePainter.row(layout.badgeColor());
        int color = row == 2 ? layout.badgeColor() : PlatePainter.WHITE;
        float x = box.textX(), y = box.textY();
        int cell = style.shield() ? (style.evolved() ? 5 : 2)
                : style.evolved() ? 1 : 0;
        float w = box.width()+2, h = box.bodyHeight()+2;
        // 强化只增加外轮廓，不覆盖英雄、觉醒或持盾身份。
        if (layout.boosted() && BadgeBoostRenderer.shader() != null) {
            var boost = new PlatePainter(context, true);
            boost.icon(cell,row,w*2,h*2,x,y,w+2,h+2,0xFFFFCA45);
            if (style.hero()) boost.icon(3,0,48,24,x,box.bodyTop()-box.topHeight()*.47f,
                    26,box.topHeight()*1.2f+2,0xFFFFCA45);
        }
        var p = new PlatePainter(context);
        if (style.hero()) {
            p.icon(3,0,48,24,x,box.bodyTop()-box.topHeight()*.47f,
                    24,box.topHeight()*1.2f,PlatePainter.WHITE);
        }
        // 牌体四周多取 2 像素透明边，保留抗锯齿边缘。
        p.icon(cell,row,w*2,h*2,x,y,w,h,color);
        // 画面里数字略向左上压。窄的「11」空白最多，宽字组合收一点，防止墨线碰边。
        float shift = style.hero() ? .2f : style.shield() ? .65f : 1.15f;
        float rise = style.evolved() ? 2.05f : style.shield() ? 1.65f : 1.1f;
        label(p,box.label(),x,y-rise,shift,style.textColor());
    }

    /** 只在三位数或较宽的组合上收字距。细窄的 1 不占用整个等宽字格。 */
    private static void label(PlatePainter p, String text, float x, float y, float shift, int color) {
        float advance = 0;
        for (int i=0;i<text.length();i++) advance += width(text.charAt(i));
        float scale = Math.min(.5f,14f/advance);
        x -= advance * scale * .5f + shift * (advance >= 28 ? .63f : 1f);
        for (int i=0;i<text.length();i++) {
            int digit = text.charAt(i)-'0';
            float span = width(text.charAt(i))*scale;
            if (digit >= 0 && digit <= 9) {
                p.icon(digit%8,3+digit/8,24,36,x+span*.5f,y,24*scale,18,color);
            }
            x += span;
        }
    }

    private static float width(char ch) {
        return switch (ch) { case '1' -> 12; case '4' -> 17; default -> 16; };
    }
}
