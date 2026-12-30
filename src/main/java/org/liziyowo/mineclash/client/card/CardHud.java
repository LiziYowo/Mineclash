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
    private static float progress, displayedElixir, partial, scale;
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
        pitch = Math.min(42,378/slots);
        faceW = pitch-6;
        faceH = Math.round(faceW*1.23f);
        width = pitch*slots+16;
        fullHeight = faceH+47;
        scale=handScale(g.guiWidth(),g.guiHeight(),width,fullHeight,mc.getWindow().getGuiScale(),
                org.liziyowo.mineclash.CRConfig.HAND_SCALE.get());
        float dt = Mth.clamp(clock.getRealtimeDeltaTicks(),.01f,2f);
        float target = (float)ClientCardState.elixir();
        if (progress == 0 || displayedElixir > target || target - displayedElixir > 1) displayedElixir = target;
        else displayedElixir = Mth.lerp(1-(float)Math.exp(-.82*dt),displayedElixir,target);
        progress = Mth.clamp(progress+(active?.29f:-.37f)*dt,0f,1f);
        shift = Math.round(fullHeight*scale*(1-(float)Math.pow(1-progress,3)));
        if (progress==0) shift=0;
        vitals = mc.gameMode.canHurtPlayer();
        partial = clock.getGameTimeDeltaPartialTick(false);
        float easing=1-(float)Math.exp(-.87*dt);
        for (int i=0; i<slots; i++)
            lift[i]=Mth.lerp(easing,lift[i],ClientCardState.cardsFocused() && i==ClientCardState.selectedSlot()?1f:0f);
    }

    // With auto GUI scale the same full-screen window can be 427 or 960 logical units wide.
    // Cap the screen footprint, then land atlas texels on an even submultiple of a screen pixel.
    static float handScale(int screenWidth,int screenHeight,int stripWidth,int stripHeight,double guiScale,double multiplier) {
        double w=Math.clamp(screenWidth*.62,252,348);
        double h=Math.clamp(screenHeight*.235,57,81);
        double ideal=Math.min(w/stripWidth,h/stripHeight)*multiplier;
        double max=Math.min((screenWidth-8.)/stripWidth,Math.max(64,screenHeight*.30)/stripHeight);
        double grid=Math.max(2,guiScale*2);
        double rounded=Math.round(ideal*grid)/grid;
        double result=(Math.abs(rounded-ideal)>.044?ideal:rounded);
        double widthLimit=screenWidth*.8/stripWidth*multiplier;
        return (float)Math.min(max,Math.max(.52,Math.min(widthLimit,result)));
    }

    public static void render(GuiGraphics g, DeltaTracker clock) {
        if (!isVisible()) return;
        Minecraft mc=Minecraft.getInstance();
        if (mc.player==null) return;
        int left = 0, top = 0, bottom = fullHeight;
        int y=g.guiHeight()-shift;
        if (ClientCardState.itemsFocused()) {
            int x=g.guiWidth()/2-91+mc.player.getInventory().selected*20;
            begin();
            edge(g,BRASS,x-2,y-24,25,25);
        }
        drawWings(g,g.guiWidth()/2,y);
        g.pose().pushPose();
        g.pose().translate((g.guiWidth()-width*scale)*.5f,y,0);
        g.pose().scale(scale,scale,1);
        begin();
        // Just the sill behind the portraits. The gaps are transparent to the world.
        strip(g,left,bottom-34,width,10,128,256,20,10);
        strip(g,left+1,bottom-24,width-2,22,0,256,44,13);
        for (int i=0; i<slots; i++) {
            if (i!=ClientCardState.selectedSlot()) slot(g,left,top,i);
        }
        slot(g,left,top,ClientCardState.selectedSlot());
        drawMeters(g,left+10,bottom-13,width-20);
        g.pose().popPose();
        RenderSystem.setShaderColor(1,1,1,1);
        RenderSystem.disableBlend();
    }

    private static void drawWings(GuiGraphics g,int center,int top) {
        int wing = Math.min(78,center-120);
        if (wing < 24) return;
        int cy = top - 9;
        String hotkey = CardClientEvents.CARD_MODE.getTranslatedKeyMessage().getString();
        boolean pressing=CardClientEvents.holdProgress()>.2f;
        String cue=pressing?text("hold",hotkey).getString():text(ClientCardState.itemsFocused()?"bar.hotbar":"bar.hand").getString();
        if (pressing && wing<43) cue=hotkey;
        int amount = Math.min(wing,Math.max(33,Minecraft.getInstance().font.width(cue)+30));
        int start = center-116-amount;
        begin();
        strip(g,start,cy-7,amount,15,128,280,28,12);
        icon(g,pressing?BOOK:ClientCardState.itemsFocused()?CHEST:CARDS,start+4,cy-7,14);
        label(g,cue,start+amount/2f+8,cy,amount-23,1f,WHITE,0xff101b2b,false);
        float hold=CardClientEvents.holdProgress();
        if (hold>0) g.fill(start+5,cy+7,start+5+(int)((amount-10)*hold),cy+8,GOLD_TEXT);

        ResourceLocation id=ClientCardState.selectedCard();
        if (id==null) return;
        // A troop's composition is communicated by the world preview, never appended to its name.
        String title=name(id).getString();
        int span=Math.min(wing,Math.max(34,Minecraft.getInstance().font.width(title)+16));
        int end=center+116+span;
        begin();
        strip(g,end-span,cy-7,span,15,128,280,28,12);
        label(g,title,end-span/2f,cy,span-8,1f,ClientCardState.itemsFocused()?MUTED:0xffffe4a3,0xff261a19,false);
    }

    private static void slot(GuiGraphics g,int left,int top,int slot) {
        if (slot<0 || slot>=slots) return;
        var player = Minecraft.getInstance().player;
        boolean selected = ClientCardState.cardsFocused() && slot==ClientCardState.selectedSlot();
        int cx = left+8+slot*pitch+pitch/2;
        int x = cx-faceW/2;
        int y = top+14-Math.round(lift[slot]*8);
        if (selected) {
            x+=Math.round((float)Math.sin(ClientCardState.failed()*12)*2*ClientCardState.failed());
            y+=Math.round(ClientCardState.played()*4);
        }
        int base=y+faceH;
        int emblem=emblem(CardDeckRules.slotType(player,slot));
        var deck=ClientCardState.deck();
        begin();
        if (slot>=deck.size()) {
            g.fill(x+2,y+1,x+faceW-2,base-1,0x64060f1b);
            begin();
            RenderSystem.setShaderColor(1,1,1,.66f);
            edge(g,EMPTY_SLOT,x,y,faceW,faceH);
            icon(g,emblem<0?PLUS:emblem,cx-7,y+faceH/2-7,14);
            keycap(g,cx,base+1,12,0,slot+1);
            return;
        }
        var id=deck.get(slot);
        var d=CardDefinitions.cardOrNull(id);
        if (d==null) return;
        CardPlay action=ClientCardState.play(slot);
        int charge=action==null ? d.elixirCost():action.cost();
        boolean enough=action!=null && ClientCardState.elixir()+1e-5>=charge;
        boolean ready=action!=null && action.charged();
        boolean canCharge=action!=null && action.eligible(player,slot);
        int cd=ClientCardState.cooldownRemaining(id);
        float fraction=Mth.clamp((cd-partial)/Math.max(1f,d.cooldownTicks()),0,1);
        if (selected || ready) edge(g,selected?BRASS:AMETHYST,x-3,y-3,faceW+6,faceH+6);
        if (ClientCardState.itemsFocused()) RenderSystem.setShaderColor(.76f,.78f,.82f,1);
        else if (!enough || cd>0) RenderSystem.setShaderColor(.53f,.56f,.66f,1);
        face(g,id,ready,x,y,faceW,faceH);
        if (action!=null && action.mirror()) {
            int iw=Math.round(faceW*.59f), ih=Math.round(faceH*.58f);
            face(g,action.face(),action.evolved(),cx-iw/2,y+(faceH-ih)/2,iw,ih);
        }
        begin();
        if (cd>0) {
            g.fill(x+1,base-6,x+faceW-1,base-3,0xda0d1531);
            g.fill(x+2,base-5,x+2+Math.round((faceW-4)*(1-fraction)),base-4,0xff94ecff);
        }
        cost(g,x-5,y-5,pitch>=38?18:15,action==null && HandPartner.mirror(id)?-1:charge,enough);
        begin();
        if (emblem>=0) icon(g,emblem,x+faceW-9,y-3,12);
        if (action!=null && action.skill()) icon(g,SWORD,x+faceW-13,base-13,13);
        keycap(g,cx,base+1,13,selected?1:0,slot+1);
        if (canCharge) {
            int n=d.evolution().get().cycles(), done=ClientCardState.evolutionCycles(id);
            int spacing=Math.max(1,Math.min(5,(faceW-14)/Math.max(1,n)));
            begin();
            for (int i=0;i<n;i++) {
                int side=(i&1)==0?-1:1;
                int dx=side*(10+(i/2)*spacing);
                icon(g,i<done?CYCLE_FULL:CYCLE_EMPTY,cx+dx-3,base-4,6);
            }
        }
    }

    private static void drawMeters(GuiGraphics g,int x,int cy,int w) {
        int max=CardCollection.ELIXIR_MAX;
        int segment=vitals?Math.clamp((w-184)/max,8,16):Math.min(20,(w-23)/max);
        int meter=segment*max;
        int l=x+(w-meter-19)/2;
        if (vitals) drawVitals(g,x,cy,w,l-x-5);

        // The liquid within each cell uses its own cropped UV. A fractional refill
        // never stretches the bright edge of the previous cell into the next one.
        int start=l+17, y=cy-4;
        g.fill(start-3,y-2,start+meter+2,y+11,0xff080c19);
        g.fill(start-1,y-1,start+meter+1,y,0xff674785);
        g.fill(start-1,y+9,start+meter+1,y+10,0xff534469);
        begin();
        for (int i=0;i<max;i++) {
            int bx=start+i*segment, bw=segment-1;
            slice(g,bx,y,bw,9,416,256,32,16);
            int pixels=Math.round(Mth.clamp(displayedElixir-i,0,1)*bw);
            if (pixels>0) slice(g,bx,y,pixels,9,384,256,Math.max(1,Math.round(32f*pixels/bw)),16);
        }
        cost(g,l-2,cy-11,20,(int)(ClientCardState.elixir()+1e-5),true);
    }

    private static void drawVitals(GuiGraphics g,int x,int cy,int w,int side) {
        var p=Minecraft.getInstance().player;
        float hp=Math.max(0,p.getHealth()), max=Math.max(1,p.getMaxHealth());
        int food=p.getFoodData().getFoodLevel(), extra=Mth.ceil(p.getAbsorptionAmount());
        boolean armor=compactMeters() && p.getArmorValue()>0;
        boolean air=compactMeters() && (p.isUnderWater() || p.getAirSupply()<p.getMaxAirSupply());
        int hpWidth=side-(armor?18:0);
        int mealWidth=side-(air?18:0);
        String life=Integer.toString(Mth.ceil(hp))+(extra>0?"+"+extra:"");
        int valueWidth=Math.min(Math.max(15,Minecraft.getInstance().font.width(life)+4),hpWidth-35);
        int hpTint=p.hasEffect(MobEffects.POISON)?0xffb8dc47:p.hasEffect(MobEffects.WITHER)?0xff9465ca:
                p.isFullyFrozen()?0xff56c9ff:0xffee454d;
        pips(g,x,cy,hpWidth-valueWidth,HEART,hp/max,hpTint,false);
        label(g,life,x+hpWidth-valueWidth/2f+1,cy,valueWidth-2,1f,
                extra>0?GOLD_TEXT:WHITE,0xff0b1426,false);
        int rx=x+w;
        pips(g,rx-mealWidth+16,cy,mealWidth-16,FOOD,food/20f,
                p.hasEffect(MobEffects.HUNGER)?0xffa8b94e:0xffdf8841,true);
        label(g,Integer.toString(food),rx-mealWidth+7,cy,14,1f,WHITE,0xff0b1426,false);
        if (armor) {
            begin();
            icon(g,ARMOR,x+side-16,cy-8,16);
            label(g,Integer.toString(p.getArmorValue()),x+side-8,cy,12,.9f,WHITE,0xff233558,false);
        }
        if (air) {
            int seconds=Mth.ceil(Math.max(0,p.getAirSupply())/20f);
            begin();
            icon(g,BUBBLE,rx-side,cy-8,16);
            label(g,Integer.toString(seconds),rx-side+8,cy,12,.9f,
                    seconds<=3?0xffffaaa4:WHITE,0xff1d3455,false);
        }
    }

    private static void pips(GuiGraphics g,int x,int cy,int span,int sprite,float amount,int tint,boolean backwards) {
        final int count=10;
        int size=Math.clamp(span/count+1,6,11);
        int v=cy-size/2;
        begin();
        for (int i=0;i<count;i++) {
            int ix=x+Math.round((span-size)*i/(float)(count-1));
            int step=backwards?count-1-i:i;
            float fill=Mth.clamp(amount*count-step,0,1);
            if (fill<1) slice(g,ix,v,size,size,sprite==HEART?192:224,384,32,32);
            if (fill<=0) continue;
            int pixels=Math.clamp(Math.round(fill*size),1,size);
            boolean tinted=(sprite==HEART && tint!=0xffee454d) || (sprite==FOOD && tint!=0xffdf8841);
            if (tinted) RenderSystem.setShaderColor((tint>>16&255)/255f,(tint>>8&255)/255f,(tint&255)/255f,1);
            int source=Math.round(32f*pixels/size);
            int u=tinted ? (sprite==HEART?256:288) : sprite*32;
            slice(g,ix+(backwards?size-pixels:0),v,pixels,size,u+(backwards?32-source:0),tinted?384:64,source,32);
            if (tinted) RenderSystem.setShaderColor(1,1,1,1);
        }
    }
}
