package org.liziyowo.mineclash.client.card;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import org.liziyowo.mineclash.api.HandPartner;
import org.liziyowo.mineclash.card.*;

import java.util.Arrays;

import static org.liziyowo.mineclash.client.card.CardPaint.*;

/** A world-space deploy mode still needs the actual held item, experience and food to be legible. */
public final class CardHud {
    private static final float[] lift = new float[CardDeckRules.MAX_CARD_SLOTS];
    private static float progress, displayedElixir, partial;
    private static int shift, width, fullHeight, slots, pitch, faceW, faceH;
    private static boolean vitals;

    private CardHud() {}
    public static boolean isVisible() { return shift > 0; }
    public static float currentHudShift() { return shift; }
    static boolean showVitals() { return vitals; }
    static boolean compactMeters() { return vitals && width >= 295; }

    public static void resetAnimation() {
        shift = 0;
        progress = displayedElixir = 0;
        Arrays.fill(lift, 0);
    }

    // Compute once, before the first vanilla layer. The raised hotbar and the new rack move together.
    static void prepare(GuiGraphics g, DeltaTracker clock) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || mc.player.isSpectator() || mc.options.hideGui
                || !mc.player.isAlive() || mc.gameMode == null) {
            resetAnimation();
            return;
        }
        boolean active = ClientCardState.isActive();
        if (!active && progress == 0) return;
        slots = Math.clamp(CardDeckRules.cardSlots(mc.player), 1, lift.length);
        pitch = Math.max(14, Math.min(Math.min(42, g.guiHeight()/7+1), (g.guiWidth()-16)/slots));
        faceW = pitch-5;
        faceH = Math.round(faceW*1.23f);
        width = pitch*slots+12;
        fullHeight = faceH+35;
        float dt = Mth.clamp(clock.getRealtimeDeltaTicks(),.01f,2f);
        float target = (float)ClientCardState.elixir();
        if (progress == 0 || displayedElixir > target || target - displayedElixir > 1) displayedElixir = target;
        else displayedElixir = Mth.lerp(1-(float)Math.exp(-.82*dt),displayedElixir,target);
        progress = Mth.clamp(progress+(active?.29f:-.37f)*dt,0f,1f);
        shift = Math.round(fullHeight*(1-(float)Math.pow(1-progress,3)));
        if (progress==0) shift=0;
        vitals = mc.gameMode.canHurtPlayer();
        partial = clock.getGameTimeDeltaPartialTick(false);
        float easing=1-(float)Math.exp(-.87*dt);
        for (int i=0; i<slots; i++)
            lift[i]=Mth.lerp(easing,lift[i],i==ClientCardState.selectedSlot()?1f:0f);
    }

    public static void render(GuiGraphics g, DeltaTracker clock) {
        if (!isVisible()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player==null) return;
        int left=(g.guiWidth()-width)/2, top=g.guiHeight()-shift;
        begin();
        drawWings(g,left,top);
        frame(g,STEEL,left,top+5,width,fullHeight-6);
        frame(g,WOOD,left+3,top+8,width-6,faceH+7);
        tiles(g,true,left+7,top+12,width-14,faceH-1);
        for (int i=0;i<slots;i++) if (i!=ClientCardState.selectedSlot()) slot(g,left,top,i);
        slot(g,left,top,ClientCardState.selectedSlot());
        drawMeters(g,left+7,top+fullHeight-12,width-14);
        RenderSystem.setShaderColor(1,1,1,1);
        RenderSystem.disableBlend();
    }

    private static void drawWings(GuiGraphics g,int left,int top) {
        int wing=width/2-120;
        if (wing<36) return;
        var mc=Minecraft.getInstance();
        int y=top-17;
        frame(g,SLATE,left+4,y,wing,18);
        icon(g,BOOK,left+7,y+1,15);
        String hotkey=CardClientEvents.CARD_MODE.getTranslatedKeyMessage().getString();
        String cue=wing<55?hotkey:text("hold",hotkey).getString();
        centered(g,cue,left+13+wing/2,y+9,wing-22,WHITE);
        float hold=CardClientEvents.holdProgress();
        if (hold>0) g.fill(left+8,y+15,left+8+(int)((wing-8)*hold),y+16,GOLD_TEXT);
        int end=left+width-4;
        ResourceLocation id=ClientCardState.selectedCard();
        if (id==null) return;
        CardPlay play=ClientCardState.play(ClientCardState.selectedSlot());
        String label=play!=null && play.skill()?text("ability").getString():name(play!=null?play.face():id).getString();
        if (play!=null && !play.skill()) {
            int count=0;
            for (var group:play.groups()) count+=group.count();
            if (play.groups().size()==2 && play.groups().getFirst().count()==1) label+=" +"+(count-1);
            else if (count>1) label+=" ×"+count;
        }
        begin();
        frame(g,SLATE,end-wing,y,wing,18);
        centered(g,label,end-wing/2,y+9,wing-8,GOLD_TEXT);
    }

    private static void slot(GuiGraphics g,int left,int top,int slot) {
        if (slot<0 || slot>=slots) return;
        boolean selected=slot==ClientCardState.selectedSlot();
        int cx=left+6+slot*pitch+pitch/2;
        int x=cx-faceW/2, y=top+11-Math.round(lift[slot]*7);
        if (selected) {
            x+=Math.round((float)Math.sin(ClientCardState.failed()*12)*2*ClientCardState.failed());
            y+=Math.round(ClientCardState.played()*4);
        }
        int emblem=emblem(CardDeckRules.slotType(Minecraft.getInstance().player,slot));
        begin();
        var deck=ClientCardState.deck();
        if (slot>=deck.size()) {
            frame(g,SOCKET,x-1,y-1,faceW+2,faceH+2);
            icon(g,emblem<0?PLUS:emblem,cx-6,y+faceH/2-6,12);
            if (slot==deck.size() && deck.isEmpty())
                centered(g,CardClientEvents.CARD_MODE.getTranslatedKeyMessage().getString(),cx,y+faceH-7,faceW-4,MUTED);
            return;
        }
        var id=deck.get(slot);
        var d=CardDefinitions.cardOrNull(id);
        if (d==null) return;
        CardPlay action=ClientCardState.play(slot);
        int cost=action==null ? d.elixirCost():action.cost();
        boolean enough=action!=null && ClientCardState.elixir()+1e-5>=cost;
        boolean ready=action!=null&&action.charged();
        boolean canCharge=emblem>=0 && action!=null && action.eligible(Minecraft.getInstance().player,slot);
        if (selected) frame(g,GOLD,x-3,y-3,faceW+6,faceH+6);
        else if (ready) frame(g,VIOLET,x-2,y-2,faceW+4,faceH+4);
        else {
            g.fill(x+1,y+1,x+faceW,y+faceH+2,0xa0060b14);
            begin();
        }
        face(g,id,ready,x,y,faceW,faceH);
        if (action!=null && action.mirror()) {
            int insetW=Math.round(faceW*.59f), insetH=Math.round(faceH*.58f);
            begin();
            face(g,action.face(),action.evolved(),cx-insetW/2,y+(faceH-insetH)/2,insetW,insetH);
        }
        int cooldown=ClientCardState.cooldownRemaining(id);
        float cd=Mth.clamp((cooldown-partial)/Math.max(1f,d.cooldownTicks()),0,1);
        if (!enough || cd>0f) {
            int until = enough?Math.max(1,Math.round(faceH*cd)):faceH;
            g.fill(x,y,x+faceW,y+until,0x9e0b1527);
            if (cd>0) g.fill(x+1,y+until-1,x+faceW-1,y+until,0xb3bfe5ff);
        }
        begin();
        cost(g,x-3,y-3,pitch>=38?15:13,action==null&&HandPartner.mirror(id)?-1:cost,enough);
        begin();
        if (emblem>=0) icon(g,emblem,x+faceW-10,y-3,13);
        if (action!=null && action.skill()) icon(g,SWORD,x+faceW-14,y+faceH-14,14);
        g.fill(x+1,y+faceH-10,x+11,y+faceH,selected?0xeb7e3d10:0xe60e192b);
        centered(g,Integer.toString(slot+1),x+6,y+faceH-5,9,WHITE);
        if (canCharge) {
            int n=d.evolution().get().cycles(), done=ClientCardState.evolutionCycles(id);
            int step=Math.max(1,Math.min(7,(faceW-12)/n));
            int start=x+faceW-1-n*step;
            for (int i=0;i<n;i++) {
                int bx=start+i*step;
                g.fill(bx,y+faceH-5,bx+step,y+faceH,0xff251238);
                g.fill(bx,y+faceH-4,bx+Math.max(1,step-1),y+faceH-1,i<done?0xffff87f7:0xff744d87);
            }
        }
        if (selected) {
            g.fill(cx-5,y+faceH+2,cx+5,y+faceH+4,0xffffc956);
            g.fill(cx-3,y+faceH+4,cx+3,y+faceH+5,0xffffed98);
        }
    }

    private static void drawMeters(GuiGraphics g,int x,int cy,int w) {
        var p=Minecraft.getInstance().player;
        int middle=vitals ? ((w-32)*45/100)/10*10 : Math.min(200,w-40);
        int side=(w-middle-16)/2;
        int mid=x+side;
        if (vitals) {
            float hp=Math.max(0,p.getHealth()), max=Math.max(1,p.getMaxHealth());
            boolean poison=p.hasEffect(MobEffects.POISON), wither=p.hasEffect(MobEffects.WITHER);
            int hpColor=poison?0xff92c33e:wither?0xff9965a2:p.isFullyFrozen()?0xff76cef8:0xffea4249;
            int shine=poison?0xffd6ee83:wither?0xffddafff:p.isFullyFrozen()?0xffcbf5ff:0xffff9296;
            int food=p.getFoodData().getFoodLevel();
            int absorb=Mth.ceil(p.getAbsorptionAmount());
            boolean armor=compactMeters() && p.getArmorValue()>0;
            boolean air=compactMeters() && (p.isUnderWater() || p.getAirSupply()<p.getMaxAirSupply());
            int lifeW=side-22-(armor?19:0), foodW=side-22-(air?19:0);
            fillGauge(g,x+12,cy-4,lifeW,hp/max,hpColor,shine);
            if (absorb>0) g.fill(x+13,cy+4,x+13+Math.round((lifeW-2)*Math.min(absorb/max,1f)),cy+5,0xffffd24c);
            String hpText=Integer.toString(Mth.ceil(hp))+(absorb>0?"+"+absorb:"");
            centered(g,hpText,x+12+lifeW/2,cy,lifeW-3,absorb>0?GOLD_TEXT:WHITE);
            int rx=x+w-14-foodW;
            boolean hunger=p.hasEffect(MobEffects.HUNGER);
            fillGauge(g,rx,cy-4,foodW,food/20f,hunger?0xff889534:0xffdc7627,hunger?0xffe8ed7a:0xffffc15a);
            centered(g,String.valueOf(food),rx+foodW/2,cy,foodW-3,WHITE);
            begin();
            icon(g,HEART,x-1,cy-7,16);
            icon(g,FOOD,x+w-16,cy-8,16);
            if (armor) {
                int ax=x+side-25;
                icon(g,ARMOR,ax-1,cy-8,17);
                String value=Integer.toString(p.getArmorValue());
                var font=Minecraft.getInstance().font;
                g.drawString(font,value,ax+7-font.width(value)/2,cy-4,0xff162746,false);
            }
            if (air) {
                int seconds=Mth.ceil(Math.max(0,p.getAirSupply())/20f);
                begin();
                icon(g,BUBBLE,rx-19,cy-8,16);
                centered(g,Integer.toString(seconds),rx-11,cy+1,13,seconds<=3?0xffffaca4:WHITE);
            }
        }
        int left=mid+15, barY=cy-5;
        g.fill(left-2,barY-1,left+middle+1,barY+11,0xff080917);
        for (int i=0;i<CardCollection.ELIXIR_MAX;i++) {
            int bx=left+i*middle/10, bw=middle/10-1;
            g.fill(bx,barY,bx+bw,barY+10,0xff3e264e);
            int end=bx+Math.round(Mth.clamp(displayedElixir-i,0,1)*bw);
            if (end<=bx) continue;
            g.fill(bx,barY,end,barY+10,0xff9727ae);
            g.fill(bx,barY,end,barY+8,0xffd839d1);
            g.fill(bx,barY+1,end,barY+3,0xffff9def);
        }
        begin();
        cost(g,mid-3,cy-10,20,(int)(ClientCardState.elixir()+1e-5),true);
    }

    private static void fillGauge(GuiGraphics g,int x,int y,int w,float ratio,int color,int shine) {
        g.fill(x-2,y-1,x+w+1,y+10,0xff081120);
        g.fill(x,y,x+w,y+9,0xff3d394a);
        int end=x+Math.round(w*Mth.clamp(ratio,0,1));
        if (end>x) {
            g.fill(x,y,end,y+9,color);
            g.fill(x,y+1,end,y+3,shine);
        }
        for (int i=1;i<10;i++) {
            int cut=x+i*w/10;
            g.fill(cut,y,cut+1,y+9,0x51091c29);
        }
    }
}
