package org.liziyowo.mineclash.client.card;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.api.HandPartner;
import org.liziyowo.mineclash.card.*;
import org.slf4j.Logger;

import java.io.IOException;
import java.util.*;

/** Shared by the deck editor and the hand. The chrome is drawn at two texels per GUI unit. */
final class CardPaint {
    private static final Logger LOG = LogUtils.getLogger();
    private static final ResourceLocation TRIM = MineClash.prefix("textures/gui/hand/trim.png");
    static final int STEEL=0, SOCKET=1, AZURE=2, GOLD=3, SLATE=4, WOOD=5, VIOLET=6, GREEN=7;
    static final int DROP=0, HEART=1, FOOD=2, ARMOR=3, BUBBLE=4, EVO=5, WILD=6, HERO=7, BOOK=8,
            CARDS=9, SEARCH=10, ARROW=11, CHECK=12, CLOSE=13, RESET=14, MINUS=15, SPENT=16, DULL=17,
            LOCK=18, STAR=19, PLUS=20, CHEST=21, CRYSTAL=22, SWORD=23, FRAME=24;
    static final int GOLD_TEXT=0xfffcd579, MUTED=0xffa9c4df, WHITE=0xfffcfeff;
    private static final Map<Face,Art> ART = new HashMap<>();
    private static final Map<ResourceLocation,Optional<LivingEntity>> PORTRAITS = new HashMap<>();
    private record Face(ResourceLocation id, boolean evolved) {}
    private record Art(ResourceLocation texture, boolean framed, int x, int y, int w, int h, int tw, int th) {}
    private static final Art EMPTY = new Art(null, false, 0,0,1,1,1,1);
    private CardPaint() {}

    static void clear() { ART.clear(); PORTRAITS.clear(); }

    static void begin() {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1f,1f,1f,1f);
    }

    static final int UNDO=25, TRASH=26, CYCLE_EMPTY=27, CYCLE_FULL=28, IN_DECK=29, PIN=30;
    static final int BRASS=1, AMETHYST=2, ICE=3, AMBER=4, TEAL=5, EMPTY_SLOT=6, COOL=7;
    static final int ATLAS_W=512, ATLAS_H=416;

    static void slice(GuiGraphics g, int x, int y, int w, int h, int u, int v, int uw, int vh) {
        if (w>0 && h>0) g.blit(TRIM, x,y,w,h, (float)u,(float)v,uw,vh,ATLAS_W,ATLAS_H);
    }

    static void frame(GuiGraphics g, int style, int x, int y, int w, int h) {
        nine(g,style,0,x,y,w,h,true);
    }

    static void edge(GuiGraphics g,int style,int x,int y,int w,int h) {
        nine(g,style,320,x,y,w,h,false);
    }

    private static void nine(GuiGraphics g,int style,int row,int x,int y,int w,int h,boolean center) {
        int b=Math.min(6, Math.min(w,h)/2), u=64*style;
        slice(g,x,y, b,b, u,row,12,12);
        slice(g,x+b,y, w-2*b,b, u+12,row,40,12);
        slice(g,x+w-b,y, b,b, u+52,row,12,12);
        slice(g,x,y+b, b,h-2*b, u,row+12,12,40);
        if (center) slice(g,x+b,y+b, w-2*b,h-2*b, u+12,row+12,40,40);
        slice(g,x+w-b,y+b, b,h-2*b, u+52,row+12,12,40);
        slice(g,x,y+h-b, b,b, u,row+52,12,12);
        slice(g,x+b,y+h-b, w-2*b,b, u+12,row+52,40,12);
        slice(g,x+w-b,y+h-b, b,b, u+52,row+52,12,12);
    }

    static void strip(GuiGraphics g,int x,int y,int w,int h,int u,int v,int sourceH,int cap) {
        int b=Math.min(cap,w/2);
        slice(g,x,y,b,h,u,v,b*2,sourceH);
        slice(g,x+b,y,w-2*b,h,u+b*2,v,128-4*b,sourceH);
        slice(g,x+w-b,y,b,h,u+128-2*b,v,b*2,sourceH);
    }

    static void tiles(GuiGraphics g,int material,int x,int y,int w,int h) {
        int u=material==WOOD?0:material==STEEL?320:192;
        int step=material==WOOD||material==STEEL?96:64;
        for (int dy=0;dy<h;dy+=64) for (int dx=0;dx<w;dx+=step) {
            int dw=Math.min(step,w-dx), dh=Math.min(64,h-dy);
            slice(g,x+dx,y+dy,dw,dh,u,128,dw*2,dh*2);
        }
    }

    static void bracket(GuiGraphics g,int x,int y,int turn) {
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(turn*90));
        slice(g,0,0,14,14,352,256,32,32);
        g.pose().popPose();
    }

    static void icon(GuiGraphics g,int n,int x,int y,int size) {
        slice(g,x,y,size,size,32*(n&15),64+32*(n>>4),32,32);
    }

    static void centered(GuiGraphics g, String s, int cx, int cy, int maxWidth, int color) {
        label(g,s,cx,cy,maxWidth,1f,color,0,false);
    }

    // Use live Minecraft text for every value. Only the backing and ornamentation are sprites.
    // Measuring the formatted string also covers remapped hotkeys, resource-pack fonts and larger costs.
    static void label(GuiGraphics g,String s,float cx,float cy,int maxWidth,float size,
                      int color,int outline,boolean bold) {
        var font=Minecraft.getInstance().font;
        if (s.isEmpty() || maxWidth<1) return;
        var text=Component.literal(s);
        if (bold) text.withStyle(net.minecraft.ChatFormatting.BOLD);
        int width=font.width(text);
        if (width==0) return;
        float scale=Math.min(size,maxWidth/(float)width);
        double grid=Minecraft.getInstance().getWindow().getGuiScale();
        float x=(float)(Math.round((cx-width*scale*.5)*grid)/grid);
        float y=(float)(Math.round((cy-3.6*scale)*grid)/grid);
        g.pose().pushPose();
        g.pose().translate(x,y,0);
        g.pose().scale(scale,scale,1);
        if (outline!=0) {
            font.drawInBatch8xOutline(text.getVisualOrderText(),0,0,color,outline,g.pose().last().pose(),
                    g.bufferSource(),net.minecraft.client.renderer.LightTexture.FULL_BRIGHT);
            g.flush();
        } else g.drawString(font,text,0,0,color,true);
        g.pose().popPose();
    }

    static void cost(GuiGraphics g,int x,int y,int size,int amount,boolean affordable) {
        begin();
        icon(g,affordable?DROP:SPENT,x,y,size);
        String value=amount<0?"?":Integer.toString(amount);
        label(g,value,x+size*.49f,y+size*.566f,size-5,size*(value.length()>1?.051f:.057f),
                affordable?WHITE:0xffffc5d3,0xff500045,true);
    }

    static void keycap(GuiGraphics g,int centerX,int centerY,int size,int style,int number) {
        begin();
        int width=Math.round(size*1.16f);
        slice(g,centerX-width/2,centerY-size/2,width,size,style*36,384,36,30);
        label(g,Integer.toString(number),centerX,centerY-.4f,width-5,Math.min(1.05f,size/13f),
                style==1?0xfffff4c2:WHITE,0,false);
    }

    static int emblem(CardSlotType slot) {
        return switch (slot) {
            case EVOLUTION -> EVO;
            case WILD -> WILD;
            case HERO -> HERO;
            default -> -1;
        };
    }

    static Component name(ResourceLocation id) {
        CardDefinition d=CardDefinitions.cardOrNull(id);
        if (HandPartner.card(id)!=null) return Component.translatable("item."+id.toLanguageKey());
        String fallback= d==null ? id.toString() : BuiltInRegistries.ENTITY_TYPE.getOptional(d.unit())
                .map(t->t.getDescription().getString()).orElse(id.getPath());
        return Component.translatableWithFallback("card."+id.toLanguageKey(),fallback);
    }

    static Component text(String suffix, Object... args) {
        return Component.translatable("screen.mineclash.cards."+suffix,args);
    }

    // Full cards have different amounts of transparent padding, even within a single family.
    // Find the real bounds on the first draw after a reload, not once per frame.
    private static Art load(ResourceLocation texture,boolean framed) {
        if (texture==null) return null;
        var resource=Minecraft.getInstance().getResourceManager().getResource(texture);
        if (resource.isEmpty()) return null;
        if (!framed) return new Art(texture,false,0,0,1,1,1,1);
        try (var stream=resource.get().open(); NativeImage image=NativeImage.read(stream)) {
            int w=image.getWidth(), h=image.getHeight(), x1=w, y1=h, x2=-1, y2=-1;
            for (int y=0;y<h;y++) for (int x=0;x<w;x++) {
                if ((image.getPixelRGBA(x,y)>>>24)<20) continue;
                x1=Math.min(x1,x); y1=Math.min(y1,y); x2=Math.max(x2,x); y2=Math.max(y2,y);
            }
            if (x2>=x1 && y2>=y1) return new Art(texture,true,x1,y1,x2-x1+1,y2-y1+1,w,h);
        } catch (IOException | RuntimeException e) {
            LOG.warn("Could not read card portrait {}", texture, e);
        }
        return null;
    }

    private static Art resolve(Face key) {
        var id=key.id;
        CardDefinition d=CardDefinitions.cardOrNull(id);
        if (d==null) return EMPTY;
        var full=id.withPath("textures/card/full/"+id.getPath()+(key.evolved?"_evolution":"")+".png");
        Art art=load(full,true);
        if (art==null) {
            var face=key.evolved ? d.evolution().flatMap(CardEvolution::face) : d.face();
            art=load(face.orElse(null),HandPartner.card(id)!=null);
        }
        if (art==null) art=load(HandPartner.art(id,key.evolved),true);
        if (art!=null) return art;
        if (key.evolved) return resolve(new Face(id,false));
        return EMPTY;
    }

    static void face(GuiGraphics g,ResourceLocation id,boolean evo,int x,int y,int w,int h) {
        CardDefinition d=CardDefinitions.cardOrNull(id);
        if (d==null) return;
        Art art=ART.computeIfAbsent(new Face(id,evo),CardPaint::resolve);
        if (art.framed) {
            float fit=Math.min(w/(float)art.w,h/(float)art.h);
            int dw=Math.round(fit*art.w),dh=Math.round(fit*art.h);
            g.blit(art.texture,x+(w-dw)/2,y+(h-dh)/2,dw,dh,(float)art.x,(float)art.y,art.w,art.h,art.tw,art.th);
            return;
        }
        var rarity=CardDefinitions.rarity(d);
        ResourceLocation frame=rarity.frame(evo,false);
        var rect=CardFrameGeometry.portrait(frame).orElse(new CardFrameGeometry.Portrait(.08f,.08f,.84f,.84f));
        int ix=x+Math.round(rect.x()*w), iy=y+Math.round(rect.y()*h);
        int iw=Math.round(rect.width()*w), ih=Math.round(rect.height()*h);
        if (art.texture!=null) {
            g.blit(art.texture,ix,iy,iw,ih,0f,0f,1,1,1,1);
        } else {
            // A mod or data pack can ship definitions before the optional full-card art pack.
            // Show the actual in-game unit within its rarity frame, never a wrong or invented card.
            var level=Minecraft.getInstance().level;
            if (level!=null) {
                var unit=d.unit();
                LivingEntity mob=PORTRAITS.computeIfAbsent(unit, type -> BuiltInRegistries.ENTITY_TYPE.getOptional(type)
                        .map(t -> t.create(level)).filter(LivingEntity.class::isInstance).map(LivingEntity.class::cast)).orElse(null);
                if (mob!=null) {
                    if (mob.level()!=level) { PORTRAITS.remove(unit); return; }
                    int size=Math.round(ih*1.59f/Math.max(.35f,mob.getBbHeight()));
                    g.fillGradient(ix,iy,ix+iw,iy+ih,0xff375d80,0xff14233e);
                    // InventoryScreen clips in absolute GUI coordinates. Moving only the pose would
                    // leave the scissor at the unscaled origin and blank the portrait on a small HUD.
                    var matrix=g.pose().last().pose();
                    float sx=matrix.m00(), sy=matrix.m11(), tx=matrix.m30(), ty=matrix.m31();
                    int x0=Math.round(ix*sx+tx), y0=Math.round(iy*sy+ty);
                    int x1=Math.round((ix+iw)*sx+tx), y1=Math.round((iy+ih)*sy+ty);
                    g.pose().pushPose();
                    try {
                        g.pose().translate(-tx/sx,-ty/sy,0);
                        g.pose().scale(1/sx,1/sy,1);
                        InventoryScreen.renderEntityInInventoryFollowsAngle(g,x0,y0,x1,y1,Math.max(1,Math.round(size*sy)),
                                mob.getBbHeight()*.22f,-.75f,-.10f,mob);
                    } finally {
                        g.pose().popPose();
                    }
                    begin();
                }
            }
        }
        if (CardFrameGeometry.portrait(frame).isPresent()) g.blit(frame,x,y,w,h,0f,0f,1,1,1,1);
    }
}
