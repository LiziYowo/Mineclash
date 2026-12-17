package org.liziyowo.mineclash.client.healthbar.arena;

import org.liziyowo.mineclash.client.healthbar.HealthBarContext;
import org.liziyowo.mineclash.client.healthbar.HealthBarLayer;

import static org.liziyowo.mineclash.client.healthbar.arena.PlatePainter.*;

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
        // 主槽和溢出生命共用外框。内部分隔线始终留在主槽满血位置。
        float end = r + bar.overflowTrackWidth();
        p.track(row,l-inset,bar.hpTop(),end,0);
        float edge = bar.hasOverflowExtension() ? .5f : -bar.hpTop()*.14f;
        gauge(p,l,r-edge,bar.hpTop(),0,inset,tint,motion.health(),motion.trail(),motion.hit(),
                context.style().segments(),motion.pulse(),motion.progress());
        if (bar.hasOverflowExtension()) {
            float top = bar.hpTop()*.875f, bottom = bar.hpTop()*.235f;
            float x = r+.5f;
            float tail = end+bar.hpTop()*.14f;
            float fill = Math.min(tail,r+bar.overflowFillWidth()+bar.hpTop()*.14f);
            p.band(x,top,tail,bottom,bar.overflowTrailColor());
            p.band(x,top,fill,bottom,mix(bar.overflowColor(),WHITE,motion.hit()*.62f));
            p.band(r-.5f,top,r+.5f,bottom,0xFF14172E);
            if (motion.pulse() > 0 && fill > x) heal(p,x,fill,top,bottom,motion.pulse(),motion.progress());
        }
        for (var shield : bar.layerBars()) {
            float top = shield.top(), height = context.shieldStyle().height();
            p.track(row,l-inset,top,r,top+height);
            gauge(p,l,r-height*.14f,top,top+height,inset,shield.color(),
                    shield.ratio(),shield.trail(),shield.hitFlash(),1,0,1);
        }
    }

    private static void gauge(PlatePainter p, float l, float r, float t, float b, float inset,
                              int tint, float ratio, float trail, float hit, int segments, float pulse, float phase) {
        float height = b-t;
        float left = inset == 0 ? l+height*.14f : l;
        float start = inset == 0 ? left : l-inset+height*.14f;
        if (r <= left) return;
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
