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

    private static void slice(GuiGraphics g, int x, int y, int w, int h, int u, int v, int uw, int vh) {
        if (w>0 && h>0) g.blit(TRIM, x,y,w,h, (float)u,(float)v,uw,vh,512,256);
    }

    static void frame(GuiGraphics g, int style, int x, int y, int w, int h) {
        int b=Math.min(6, Math.min(w,h)/2);
        int u=64*style;
        slice(g,x,y, b,b, u,0,12,12);
        slice(g,x+b,y, w-2*b,b, u+12,0,40,12);
        slice(g,x+w-b,y, b,b, u+52,0,12,12);
        slice(g,x,y+b, b,h-2*b, u,12,12,40);
        slice(g,x+b,y+b, w-2*b,h-2*b, u+12,12,40,40);
        slice(g,x+w-b,y+b, b,h-2*b, u+52,12,12,40);
        slice(g,x,y+h-b, b,b, u,52,12,12);
        slice(g,x+b,y+h-b, w-2*b,b, u+12,52,40,12);
        slice(g,x+w-b,y+h-b, b,b, u+52,52,12,12);
    }

    static void tiles(GuiGraphics g, boolean wood, int x, int y, int w, int h) {
        for (int dy=0;dy<h;dy+=32) for (int dx=0;dx<w;dx+=32) {
            int dw=Math.min(32,w-dx), dh=Math.min(32,h-dy);
            slice(g,x+dx,y+dy,dw,dh,wood?0:64,144,dw*2,dh*2);
        }
    }

    static void icon(GuiGraphics g,int n,int x,int y,int size) {
        slice(g,x,y,size,size,32*(n&15),64+32*(n>>4),32,32);
    }

    static void centered(GuiGraphics g, String s, int cx, int cy, int maxWidth, int color) {
        var font = Minecraft.getInstance().font;
        int width = font.width(s);
        if (width==0 || maxWidth<1) return;
        if (width<=maxWidth) {
            g.drawString(font,s,cx-width/2,cy-4,color,true);
        } else {
            float scale = maxWidth/(float)width;
            g.pose().pushPose();
            g.pose().translate(cx-maxWidth/2f,cy-4*scale,0);
            g.pose().scale(scale,scale,1);
            g.drawString(font,s,0,0,color,true);
            g.pose().popPose();
        }
    }

    static void cost(GuiGraphics g,int x,int y,int size,int amount,boolean affordable) {
        int glyph=amount<0 || amount>10 ? 11 : amount;
        slice(g,x,y,size,size,128+glyph*32,affordable?144:176,32,32);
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
                    InventoryScreen.renderEntityInInventoryFollowsAngle(g,ix,iy,ix+iw,iy+ih,size,
                            mob.getBbHeight()*.22f,-.75f,-.10f,mob);
                    begin();
                }
            }
        }
        if (CardFrameGeometry.portrait(frame).isPresent()) g.blit(frame,x,y,w,h,0f,0f,1,1,1,1);
    }
}
