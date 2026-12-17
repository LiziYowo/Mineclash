package org.liziyowo.mineclash.client.healthbar.layer;

import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;

import static org.liziyowo.mineclash.client.healthbar.layer.PlatePainter.*;

/** 同一条实色队伍血槽，左端嵌入等级牌。护盾有独立上槽、容量和受击时间。 */
public final class ArenaBarLayer implements HealthBarLayer {
    @Override
    public void render(HealthBarContext context) {
        var bar = context.layout();
        if (!bar.arenaBar() || !bar.showBars()) return;
        var p = new PlatePainter(context);
        var motion = bar.motion();
        float l = bar.barLeft(), r = l + bar.barWidth();
        int row = row(bar.hpColor());
        int tint = switch (row) {
            case 0 -> 0xFF8DD0F8;
            case 1 -> 0xFFFF647C;
            default -> bar.hpColor();
        };
        float inset = bar.showBadge() && bar.arenaBadge() ? (context.badgeStyle().evolved() ? 5 : 2.8f) : 0;
        float pulse = motion.pulse();
        gauge(p,l,r,bar.hpTop(),0,inset,row,tint,motion.health(),motion.trail(),motion.hit(),
                context.style().segments(),pulse,motion.progress());
        if (bar.hasShield()) {
            gauge(p,l,r,bar.shieldTop(),bar.shieldTop()+context.shieldStyle().height(),inset,row,
                    bar.shieldColor(),motion.shield(),motion.shieldTrail(),motion.shieldHit(),1,
                    bar.overheal() ? pulse : 0,motion.progress());
        }
    }

    private static void gauge(PlatePainter p, float l, float r, float t, float b, float inset, int row,
                              int tint, float ratio, float trail, float hit, int segments, float pulse, float phase) {
        p.track(row,l-inset,t,r,b);
        float height = b-t;
        float left = inset == 0 ? l+height*.14f : l;
        float start = inset == 0 ? left : l-inset+height*.14f;
        r -= height*.14f;
        t += height*.125f;
        b -= height*.235f;
        if (height < 8) p.band(start,t,r,b,0xFF211823);
        float end = left + (r-left)*ratio;
        if (trail > ratio) p.band(end,t,left+(r-left)*trail,b,0xFFFF9A75);
        if (ratio > 0) {
            p.band(start,t,end,b,mix(tint,WHITE,hit*.62f));
            if (pulse > 0) heal(p,start,end,t,b,pulse,phase);
        }
        for (int i=1;i<segments;i++) {
            float x=left+(r-left)*i/segments;
            p.band(x-.45f,t,x+.45f,b,0xDF112344);
        }
    }

    private static void heal(PlatePainter p, float l, float r, float t, float b, float pulse, float phase) {
        // 每次治疗先闪白，再用一颗小光点标出刚填到的位置，避免长时间盖住血线。
        p.band(l,t,r,b,alpha(0xE6FFFE,pulse));
        float x = l+(r-l)*phase*(2-phase);
        p.band(Math.max(l,x-1),t,Math.min(r,x+1),b,alpha(0xFFFFFF,pulse));
        p.glint(x,t+1-phase*4,2.8f+pulse*2.4f,alpha(0xF0FFFB,pulse));
        if (r-l > 14) p.glint(r-2,t+1-phase*8,3.7f,alpha(0x90FFE9,pulse));
    }
}
