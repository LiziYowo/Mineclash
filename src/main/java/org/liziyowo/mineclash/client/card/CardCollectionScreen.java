package org.liziyowo.mineclash.client.card;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.network.PacketDistributor;
import org.liziyowo.mineclash.MineClash;
import org.liziyowo.mineclash.api.HandPartner;
import org.liziyowo.mineclash.card.*;
import org.liziyowo.mineclash.client.card.DeckLayout.Box;
import org.liziyowo.mineclash.network.SetCardDeckPayload;
import org.lwjgl.glfw.GLFW;

import java.util.*;

import static org.liziyowo.mineclash.client.card.CardPaint.*;

/** Client-side deck editor. Every edit is validated and acknowledged by the server. */
public final class CardCollectionScreen extends Screen {
    private enum Sort { COST, RARITY, LEVEL, MOD }
    private record Press(ResourceLocation id,int slot,double x,double y) {}
    private record Flight(ResourceLocation id,int slot,double x,double y,long started) {}
    private static final List<String> QUALITY=List.of("common","rare","epic","legendary","champion","hero");
    private DeckLayout ui;
    private EditBox search;
    private int limit, selected=-1, focused=-1, source;
    private Sort order=Sort.COST;
    private boolean reverse, dragging, scrubbing;
    private String query="";
    private List<String> sources=List.of();
    private List<ResourceLocation> visible=List.of();
    private Map<ResourceLocation,CardDefinition> definitions;
    private Set<ResourceLocation> owned;
    private List<ResourceLocation> draft=ClientCardState.deck();
    private int revision=ClientCardState.deckRevision();
    private final ArrayDeque<List<ResourceLocation>> awaiting=new ArrayDeque<>();
    private final ArrayDeque<List<ResourceLocation>> history=new ArrayDeque<>();
    private Press pressed;
    private Press replacing;
    private Flight flying;
    private float scroll, destination;
    private long last, hoverTime, noticeUntil, confirmUntil;
    private Component notice;
    private Object hover;
    private List<Component> tip;
    private int ownedCount, ranksVersion;

    public CardCollectionScreen() { super(text("library")); }
    @Override public boolean isPauseScreen() { return false; }

    @Override protected void init() {
        limit=CardDeckRules.cardSlots(minecraft.player);
        ui=new DeckLayout(width,height,limit);
        Box b=ui.search;
        search=new EditBox(font,b.x()+17,b.cy()-4,Math.max(8,b.w()-22),11,text("search"));
        search.setBordered(false);
        search.setMaxLength(72);
        search.setTextColor(WHITE);
        search.setValue(query);
        search.setHint(text(b.w()>126?"search.hint":"search.short"));
        search.setResponder(s -> {
            if (query.equals(s)) return;
            query=s;
            refresh(true);
        });
        addWidget(search);
        pressed=null;
        dragging=scrubbing=false;
        build();
        last=Util.getMillis();
    }

    private void build() {
        definitions=CardDefinitions.activeCards();
        owned=ClientCardState.unlockedCards();
        ranksVersion=ClientCardState.ranksVersion();
        ownedCount=(int)definitions.keySet().stream().filter(owned::contains).count();
        List<String> list=new ArrayList<>();
        list.add("");
        definitions.keySet().stream().map(ResourceLocation::getNamespace).distinct()
                .sorted(Comparator.comparing((String s) -> !s.equals(MineClash.MODID)).thenComparing(s -> s)).forEach(list::add);
        sources=List.copyOf(list);
        source=Math.min(source,sources.size()-1);
        refresh(false);
    }

    private static String mod(String ns) {
        return switch (ns) {
            case "mineclash" -> "MineClash";
            case "clashspell", "royalespells" -> "ClashSpell";
            default -> ns;
        };
    }

    private int level(ResourceLocation id) { return ClientCardState.level(id); }

    private void refresh(boolean rewind) {
        String token=query.strip().toLowerCase(Locale.ROOT);
        String ns=sources.get(source);
        Comparator<ResourceLocation> comparator=switch (order) {
            case COST -> Comparator.comparingInt(id -> definitions.get(id).elixirCost());
            case RARITY -> Comparator.comparingInt(id -> QUALITY.indexOf(definitions.get(id).rarity().getPath()));
            case LEVEL -> Comparator.comparingInt(this::level);
            case MOD -> Comparator.comparing(ResourceLocation::getNamespace);
        };
        if (reverse) comparator=comparator.reversed();
        visible=definitions.keySet().stream()
                .filter(id -> ns.isEmpty() || ns.equals(id.getNamespace()))
                .filter(id -> token.isEmpty() || id.toString().contains(token)
                        || name(id).getString().toLowerCase(Locale.ROOT).contains(token)
                        || definitions.get(id).unit().toString().contains(token))
                .sorted(Comparator.<ResourceLocation,Boolean>comparing(id -> !owned.contains(id))
                        .thenComparing(comparator).thenComparing(ResourceLocation::toString))
                .toList();
        replacing=null;
        if (rewind) scroll=destination=0;
        else scroll=destination=Math.min(destination,ui.overflow(visible.size()));
        focused=-1;
        pressed=null;
        dragging=false;
        hover=null;
    }

    @Override public void tick() {
        if (minecraft.player==null || !minecraft.player.isAlive()) { onClose(); return; }
        if (definitions!=CardDefinitions.activeCards() || owned!=ClientCardState.unlockedCards()
                || ranksVersion!=ClientCardState.ranksVersion()) build();
        int rev=ClientCardState.deckRevision();
        if (rev==revision) return;
        revision=rev;
        List<ResourceLocation> authoritative=ClientCardState.deck();
        // Several replies may have arrived in the same tick. Do not erase a later drag on an earlier ack.
        if (awaiting.contains(authoritative)) {
            do {
                if (awaiting.removeFirst().equals(authoritative)) break;
            } while (!awaiting.isEmpty());
            if (!awaiting.isEmpty() && !authoritative.equals(draft)) return;
        }
        if (!draft.equals(authoritative)) {
            draft=authoritative;
            flying=null;
            pressed=null;
            replacing=null;
            selected=-1;
            history.clear();
        }
        awaiting.clear();
    }

    private void banner(String key) {
        notice=text(key);
        noticeUntil=Util.getMillis()+1650;
    }

    private void sound(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK.value(),pitch,.35f));
    }

    private void change(List<ResourceLocation> next, boolean remember) {
        if (next==null || draft.equals(next)) return;
        if (remember) {
            if (history.size()>=24) history.removeFirst();
            history.addLast(draft);
        }
        draft=List.copyOf(next);
        if (awaiting.size()>=32) awaiting.removeFirst();
        awaiting.addLast(draft);
        PacketDistributor.sendToServer(new SetCardDeckPayload(draft));
        confirmUntil=noticeUntil=0;
        replacing=null;
        selected=-1;
        flying=null;
        sound(1.19f);
    }

    private void place(ResourceLocation id,int slot,double x,double y) {
        if (!owned.contains(id)) { banner("notice_locked"); return; }
        if (slot<0 || slot>draft.size()) { banner("notice_contiguous"); return; }
        var next=CardDeckEditing.place(draft,slot,id,limit);
        if (next==null || draft.equals(next)) { selected=-1; return; }
        change(next,true);
        flying=new Flight(id,draft.indexOf(id),x,y,Util.getMillis());
    }

    private void choose(ResourceLocation id,double x,double y) {
        if (!owned.contains(id)) { banner("notice_locked"); return; }
        if (selected>=0) place(id,selected,x,y);
        else if (draft.contains(id)) change(CardDeckEditing.remove(draft,id),true);
        else if (draft.size()<limit) place(id,draft.size(),x,y);
        else {
            replacing=replacing!=null && replacing.id.equals(id) ? null : new Press(id,-1,x,y);
            sound(1.06f);
        }
    }

    private void chooseSlot(int i) {
        if (i>draft.size()) { banner("notice_contiguous"); return; }
        if (replacing!=null) {
            var next=replacing;
            replacing=null;
            place(next.id,i,next.x,next.y);
            return;
        }
        selected=selected==i ? -1 : i;
        noticeUntil=0;
        sound(1.02f);
    }

    private int slot(double x,double y) {
        for (int i=0;i<limit;i++) if (ui.slot(i).inside(x,y)) return i;
        return -1;
    }

    private int index(double x,double y) {
        if (!ui.well.inside(x,y)) return -1;
        int first=firstVisible();
        for (int i=first;i<visible.size();i++) {
            Box cell=ui.entry(i,Math.round(scroll));
            if (cell.y()>=ui.well.bottom()) break;
            if (cell.inside(x,y)) return i;
        }
        return -1;
    }

    private int firstVisible() { return Math.max(0,Math.round(scroll)/ui.stepY*ui.columns); }
    private void setScroll(float v) { destination=Mth.clamp(v,0f,ui.overflow(visible.size())); }

    private CardSlotType role(int i) { return CardDeckRules.slotType(minecraft.player,i); }
    private boolean evolution(ResourceLocation id,int i) {
        var d=definitions.get(id);
        return i>=0 && role(i).evolutionCapable() && d!=null && d.evolution().isPresent();
    }

    private static void box(GuiGraphics g, Box b, int style) {
        begin();
        frame(g,style,b.x(),b.y(),b.w(),b.h());
    }

    private void button(GuiGraphics g,Box b,int style,int icon,String label,int mx,int my,String help) {
        boolean over=b.inside(mx,my);
        box(g,b,over?AZURE:style);
        if (icon>=0) {
            int side=Math.min(b.h()-4,16);
            icon(g,icon,b.cx()-side/2,b.cy()-side/2,side);
        }
        if (label!=null) centered(g,label,b.cx(),b.cy(),b.w()-7,WHITE);
        if (over && help!=null) tooltip(b,List.of(text(help)));
    }

    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        long now=Util.getMillis();
        float dt=Math.clamp((now-last)/1000f,0,.1f);
        last=now;
        scroll=Mth.lerp(1f-(float)Math.exp(-dt*22),scroll,destination);
        tip=null;
        Box p=ui.panel;
        g.fillGradient(0,0,width,height,0x68020c1a,0xb4000712);
        g.fill(p.x()+2,p.y()+3,p.right()-2,p.bottom()+1,0x62000913);
        box(g,p,STEEL);
        drawLibrary(g,mx,my,partial);
        drawDeck(g,mx,my,now);
        if (tip==null) hover=null;
        if (dragging && pressed!=null) {
            lifted(g,pressed.id,mx,my,ui.faceW,ui.faceH,evolution(pressed.id,slot(mx,my)));
        } else if (flying!=null) {
            float t=(now-flying.started)/245f;
            if (t>=1f) flying=null;
            else {
                Box to=ui.slot(flying.slot);
                float u=1-(1-t)*(1-t)*(1-t);
                int x=(int)Mth.lerp(u,flying.x,to.cx()), y=(int)(Mth.lerp(u,flying.y,to.cy())-23*Math.sin(Math.PI*t));
                lifted(g,flying.id,x,y,ui.deckW,ui.deckH,evolution(flying.id,flying.slot));
            }
        } else if (notice!=null && now<noticeUntil) {
            String s=notice.getString();
            int w=Math.min(width-12,font.width(s)+22);
            frame(g,GOLD,(width-w)/2,ui.panel.bottom()-26,w,20);
            centered(g,s,width/2,ui.panel.bottom()-16,w-10,WHITE);
        } else if (tip!=null && now-hoverTime>390) g.renderComponentTooltip(font,tip,mx,my);
        RenderSystem.setShaderColor(1,1,1,1);
        RenderSystem.disableBlend();
    }

    private void lifted(GuiGraphics g,ResourceLocation id,int x,int y,int w,int h,boolean evo) {
        g.pose().pushPose();
        g.pose().translate(0,0,160);
        begin();
        frame(g,GOLD,x-w/2-3,y-h/2-3,w+6,h+6);
        face(g,id,evo,x-w/2,y-h/2,w,h);
        g.pose().popPose();
    }

    private void drawLibrary(GuiGraphics g,int mx,int my,float partial) {
        Box lib=ui.library, b=ui.search;
        box(g,lib,SLATE);
        tiles(g,false,lib.x()+4,lib.y()+4,lib.w()-8,lib.h()-8);
        int cy=(lib.y()+b.y())/2+1;
        int size=ui.small?17:23;
        icon(g,CHEST,lib.x()+9,cy-size/2,size);
        int x=lib.x()+size+14;
        g.drawString(font,title,x,cy-4,GOLD_TEXT,true);
        String count=source==0 && query.isBlank()?ownedCount+" / "+definitions.size():text("match_count",visible.size()).getString();
        g.drawString(font,count,lib.right()-12-font.width(count),cy-4,MUTED,true);
        box(g,b,search.isFocused()?AZURE:SOCKET);
        icon(g,SEARCH,b.x()+3,b.cy()-6,12);
        search.render(g,mx,my,partial);
        button(g,ui.source,source==0?SLATE:VIOLET,-1,source==0?text("all").getString():mod(sources.get(source)),mx,my,"filter");
        button(g,ui.sort,SLATE,-1,text("sort."+order.name().toLowerCase(Locale.ROOT)).getString(),mx,my,"sort");
        box(g,ui.direction,ui.direction.inside(mx,my)?AZURE:SLATE);
        int a=ui.direction.cx(), c=ui.direction.cy();
        g.pose().pushPose();
        g.pose().translate(a,c,0);
        if (reverse) g.pose().scale(1,-1,1);
        icon(g,ARROW,-6,-6,12);
        g.pose().popPose();
        if (ui.direction.inside(mx,my)) tooltip(ui.direction,List.of(text(reverse?"sort.descending":"sort.ascending")));
        Box well=ui.well;
        g.enableScissor(well.x(),well.y(),well.right(),well.bottom());
        int at=index(mx,my);
        for (int i=firstVisible();i<visible.size();i++) {
            Box cell=ui.entry(i,Math.round(scroll));
            if (cell.y()>=well.bottom()) break;
            drawEntry(g,cell,i,at==i);
        }
        g.disableScissor();
        if (visible.isEmpty()) centered(g,text(definitions.isEmpty()?"empty_collection":"empty_search").getString(),
                well.cx(),well.cy(),well.w()-10,MUTED);
        int overflow=ui.overflow(visible.size());
        if (overflow>0) {
            int knob=knob(), top=well.y()+Math.round(scroll/overflow*(well.h()-knob));
            int sx=well.right()+2;
            g.fill(sx,well.y(),sx+4,well.bottom(),0xc2061020);
            g.fill(sx,top,sx+4,top+knob,0xff977043);
            g.fill(sx,top,sx+3,top+knob-1,GOLD_TEXT);
            g.fill(sx,top,sx+1,top+knob-1,0xffffedaa);
        }
    }

    private int knob() {
        int h=ui.well.h();
        return Math.max(16,h*h/(h+ui.overflow(visible.size())));
    }

    private void drawEntry(GuiGraphics g,Box b,int i,boolean over) {
        ResourceLocation id=visible.get(i);
        var d=definitions.get(id);
        boolean available=owned.contains(id);
        int in=draft.indexOf(id);
        int w=ui.faceW, h=ui.faceH;
        int x=b.cx()-w/2,y=b.y()+Math.max(4,(b.h()-h-8)/2);
        boolean hot=over||i==focused||replacing!=null && replacing.id.equals(id);
        begin();
        if (hot) frame(g,GOLD,x-3,y-3,w+6,h+6);
        else if (in>=0) frame(g,GREEN,x-2,y-2,w+4,h+4);
        else g.fill(x+2,y+3,x+w-1,y+h+2,0x75000613);
        begin();
        face(g,id,false,x,y,w,h);
        if (!available) {
            g.fill(x,y,x+w,y+h,0x9b0a1125);
            begin(); icon(g,LOCK,b.cx()-7,y+h/2-7,14);
        }
        begin();
        int badge=ui.small?13:16;
        cost(g,x-4,y-3,badge,HandPartner.mirror(id)?-1:d.elixirCost(),available);
        begin();
        if (d.evolution().isPresent()) icon(g,EVO,x+w-10,y-2,13);
        if (in>=0) {
            g.fill(x+w-12,y+h-11,x+w,y+h,0xf312553f);
            begin(); icon(g,CHECK,x+w-11,y+h-10,10);
        }
        centered(g,name(id).getString(),b.cx(),y+h+8,b.w()-3,hot?GOLD_TEXT:WHITE);
        if (over) cardTip(id,-1);
    }

    private void drawDeck(GuiGraphics g,int mx,int my,long now) {
        Box rack=ui.rack;
        box(g,rack,STEEL);
        int cy=(ui.search.y()+rack.y())/2+1;
        int size=ui.small?15:21;
        icon(g,HERO,rack.x()+7,cy-size/2,size);
        int tx=rack.x()+size+10;
        if (replacing!=null || selected>=0) {
            String prompt=(replacing!=null ? text("choose_slot") : text("choose_card",selected+1)).getString();
            centered(g,prompt,(tx+ui.close.x())/2,cy,ui.close.x()-tx-4,GOLD_TEXT);
        } else g.drawString(font,text("deck"),tx,cy-4,GOLD_TEXT,true);
        button(g,ui.close,SLATE,CLOSE,null,mx,my,"close");
        int y=ui.search.y();
        g.fill(rack.x()+5,y-1,rack.right()-5,y,0xff415672);
        int infoY=(y+ui.slots.y())/2;
        double mean=draft.stream().map(definitions::get).filter(Objects::nonNull)
                .mapToInt(CardDefinition::elixirCost).average().orElse(0);
        String used=draft.size()+" / "+limit;
        g.drawString(font,used,rack.x()+10,infoY-4,MUTED,true);
        String average=String.format(Locale.ROOT,"%.1f",mean);
        int ax=rack.right()-11-font.width(average);
        g.drawString(font,average,ax,infoY-4,WHITE,true);
        begin(); icon(g,DROP,ax-16,infoY-7,14);
        if (!ui.small) {
            var avg=text("mean");
            g.drawString(font,avg,ax-20-font.width(avg),infoY-4,MUTED,true);
        }
        Box slots=ui.slots;
        begin();
        frame(g,WOOD,slots.x()-2,slots.y(),slots.w()+4,slots.h());
        tiles(g,true,slots.x()+2,slots.y()+4,slots.w()-4,slots.h()-8);
        int at=slot(mx,my);
        for (int i=0;i<limit;i++) {
            var type=role(i);
            int emblem=emblem(type);
            Box b=ui.slot(i);
            int w=ui.deckW,h=ui.deckH,x=b.cx()-w/2,top=b.cy()-h/2;
            boolean target=i==at && i<=draft.size();
            boolean current=selected==i;
            int style=target?AZURE:current || replacing!=null?GOLD:SOCKET;
            begin();
            frame(g,style,x-3,top-3,w+6,h+6);
            if (i<draft.size()) {
                ResourceLocation id=draft.get(i);
                CardDefinition d=definitions.get(id);
                if (d==null) continue;
                if (flying==null || flying.slot!=i) {
                    face(g,id,evolution(id,i),x,top,w,h);
                    if (dragging && pressed!=null && pressed.slot==i) g.fill(x,top,x+w,top+h,0xa0131725);
                    begin();
                    cost(g,x-3,top-3,ui.small?12:15,HandPartner.mirror(id)?-1:d.elixirCost(),true);
                }
                if (at==i) cardTip(id,i);
            } else {
                if (i==draft.size()) icon(g,PLUS,b.cx()-7,b.cy()-7,14);
                if (at==i) tooltip(i,List.of(text("slot."+type.name().toLowerCase(Locale.ROOT)),text("tooltip.slot_empty")));
            }
            begin();
            if (emblem>=0) icon(g,emblem,x+w-9,top-3,12);
            g.fill(x,top+h-10,x+10,top+h,current?0xffa26620:0xdc091625);
            centered(g,Integer.toString(i+1),x+5,top+h-5,9,current?GOLD_TEXT:WHITE);
        }
        button(g,ui.clear,now<confirmUntil?GOLD:SLATE,now<confirmUntil?CHECK:MINUS,null,mx,my,"clear");
        button(g,ui.reset,SLATE,RESET,null,mx,my,"reset");
        button(g,ui.done,GREEN,-1,text("close").getString(),mx,my,null);
    }

    private void cardTip(ResourceLocation id,int slot) {
        var d=definitions.get(id);
        List<Component> lines=new ArrayList<>();
        lines.add(name(id).copy().withStyle(ChatFormatting.GOLD));
        if (slot>=0) lines.add(text("slot."+role(slot).name().toLowerCase(Locale.ROOT)).copy().withStyle(ChatFormatting.AQUA));
        var rarity=Component.translatableWithFallback("card.rarity."+d.rarity().toLanguageKey(),d.rarity().getPath());
        lines.add(text("tooltip.rarity",rarity).copy().withStyle(ChatFormatting.GRAY));
        lines.add(text("tooltip.level",level(id)).copy().withStyle(ChatFormatting.GRAY));
        lines.add(text("tooltip.elixir",HandPartner.mirror(id)?"+1":d.elixirCost()).copy().withStyle(ChatFormatting.LIGHT_PURPLE));
        if (d.cooldownTicks()>0) lines.add(text("tooltip.cooldown",String.format(Locale.ROOT,"%.1f",d.cooldownTicks()/20f))
                .copy().withStyle(ChatFormatting.GRAY));
        d.evolution().ifPresent(e -> lines.add(text("tooltip.evolution",e.cycles()).copy().withStyle(ChatFormatting.LIGHT_PURPLE)));
        var entry=HandPartner.card(id);
        if (entry!=null && entry.skillCost()>0) lines.add(text("ability.hint",entry.skillCost()).copy().withStyle(ChatFormatting.GOLD));
        lines.add(Component.literal(mod(id.getNamespace())).withStyle(ChatFormatting.BLUE));
        if (!owned.contains(id)) lines.add(text("locked").copy().withStyle(ChatFormatting.RED));
        else if (slot>=0) {
            lines.add(text(replacing!=null?"tooltip.swap":slot==selected?"tooltip.slot_selected":"tooltip.slot_click"));
            lines.add(text("tooltip.slot_right_remove"));
        } else {
            lines.add(text(selected>=0?"tooltip.click_place":draft.contains(id)?"tooltip.click_remove":
                    draft.size()<limit?"tooltip.click_add":"tooltip.replace"));
        }
        tooltip(slot>=0?slot:id,lines);
    }

    private void tooltip(Object key,List<Component> lines) {
        if (!Objects.equals(hover,key)) { hoverTime=Util.getMillis(); hover=key; }
        tip=lines;
    }

    private void blurSearch() {
        search.setFocused(false);
        setFocused(null);
    }

    @Override public boolean mouseClicked(double mx,double my,int btn) {
        if (ui.search.inside(mx,my)) {
            if (btn==1) search.setValue("");
            setFocused(search);
            search.setFocused(true);
            search.mouseClicked(mx,my,btn);
            return true;
        }
        blurSearch();
        focused=-1;
        if (btn!=0 && btn!=1) return false;
        if (ui.source.inside(mx,my)) {
            source=Math.floorMod(source+(btn==1?-1:1),sources.size());
            refresh(true);
        } else if (ui.sort.inside(mx,my)) {
            order=Sort.values()[Math.floorMod(order.ordinal()+(btn==1?-1:1),Sort.values().length)];
            refresh(true);
        } else if (ui.direction.inside(mx,my)) {
            reverse=!reverse;
            refresh(true);
        } else if (ui.close.inside(mx,my) || ui.done.inside(mx,my)) {
            onClose();
        } else if (ui.clear.inside(mx,my) && btn==0) {
            if (!draft.isEmpty()) {
                long now=Util.getMillis();
                if (now<confirmUntil) change(List.of(),true);
                else { confirmUntil=now+2300; banner("confirm_clear"); }
            }
        } else if (ui.reset.inside(mx,my) && btn==0) {
            change(CardDeckEditing.defaultDeck(owned,limit),true);
        } else if (mx>=ui.well.right() && mx<ui.library.right() && my>=ui.well.y()
                && my<ui.well.bottom() && ui.overflow(visible.size())>0) {
            scrubbing=true;
            seek(my);
        } else {
            int i=index(mx,my), target=slot(mx,my);
            if (i>=0) {
                ResourceLocation id=visible.get(i);
                if (!owned.contains(id)) { banner("notice_locked"); return true; }
                if (btn==1) change(CardDeckEditing.remove(draft,id),true);
                else pressed=new Press(id,-1,mx,my);
            } else if (target>=0) {
                if (btn==1) change(CardDeckEditing.removeAt(draft,target),true);
                else if (target<draft.size()) pressed=new Press(draft.get(target),target,mx,my);
                else chooseSlot(target);
            } else {
                selected=-1;
                replacing=null;
                return false;
            }
            return true;
        }
        sound(.94f);
        return true;
    }

    private void seek(double y) {
        float ratio=(float)(y-ui.well.y()-knob()/2f)/Math.max(1,ui.well.h()-knob());
        setScroll(ratio*ui.overflow(visible.size()));
        scroll=destination;
    }

    @Override public boolean mouseDragged(double x,double y,int button,double dx,double dy) {
        if (scrubbing) { seek(y); return true; }
        if (pressed==null) return super.mouseDragged(x,y,button,dx,dy);
        if (Math.abs(x-pressed.x)+Math.abs(y-pressed.y)>3) dragging=true;
        return true;
    }

    @Override public boolean mouseReleased(double mx,double my,int button) {
        if (scrubbing) { scrubbing=false; return true; }
        if (pressed==null || button!=0) return super.mouseReleased(mx,my,button);
        Press p=pressed;
        pressed=null;
        if (dragging) {
            int at=slot(mx,my);
            if (at>=0) place(p.id,at,mx,my);
            else if (p.slot>=0 && ui.well.inside(mx,my)) change(CardDeckEditing.removeAt(draft,p.slot),true);
        } else if (p.slot>=0) chooseSlot(p.slot);
        else choose(p.id,mx,my);
        dragging=false;
        return true;
    }

    @Override public boolean mouseScrolled(double x,double y,double dx,double dy) {
        if (!ui.library.inside(x,y) || scrubbing || pressed!=null) return false;
        setScroll(destination-(float)(dy*ui.stepY));
        return true;
    }

    boolean acceptsShortcut() { return !search.isFocused() && !dragging; }

    @Override public boolean keyPressed(int key,int scan,int modifiers) {
        if (search.isFocused()) {
            if (key==GLFW.GLFW_KEY_ESCAPE || key==GLFW.GLFW_KEY_ENTER) {
                blurSearch();
                if (key==GLFW.GLFW_KEY_ENTER && !visible.isEmpty()) focused=0;
                return true;
            }
            return super.keyPressed(key,scan,modifiers);
        }
        if (key==GLFW.GLFW_KEY_ESCAPE && (dragging || selected>=0 || replacing!=null)) {
            pressed=null; replacing=null; dragging=false; selected=-1; return true;
        }
        if (key==GLFW.GLFW_KEY_F && (modifiers & GLFW.GLFW_MOD_CONTROL)!=0) {
            setFocused(search); search.setFocused(true);
            search.setHighlightPos(0); search.setCursorPosition(search.getValue().length()); return true;
        }
        if (key==GLFW.GLFW_KEY_Z && (modifiers & GLFW.GLFW_MOD_CONTROL)!=0) {
            if (!history.isEmpty()) change(history.removeLast(),false);
            return true;
        }
        if (key>=GLFW.GLFW_KEY_1 && key<=GLFW.GLFW_KEY_9) {
            int slot=key-GLFW.GLFW_KEY_1;
            if (slot<limit) chooseSlot(slot);
            return true;
        }
        if (!visible.isEmpty()) {
            int offset=switch (key) {
                case GLFW.GLFW_KEY_LEFT -> -1;
                case GLFW.GLFW_KEY_RIGHT -> 1;
                case GLFW.GLFW_KEY_UP -> -ui.columns;
                case GLFW.GLFW_KEY_DOWN -> ui.columns;
                default -> 0;
            };
            if (offset!=0) {
                focused=focused<0?0:Math.clamp(focused+offset,0,visible.size()-1);
                Box b=ui.entry(focused,Math.round(destination));
                if (b.y()<ui.well.y()) setScroll(destination+b.y()-ui.well.y());
                if (b.bottom()>ui.well.bottom()) setScroll(destination+b.bottom()-ui.well.bottom());
                minecraft.getNarrator().sayNow(name(visible.get(focused)));
                return true;
            }
            if (key==GLFW.GLFW_KEY_ENTER && focused>=0) {
                Box cell=ui.entry(focused,Math.round(scroll));
                choose(visible.get(focused),cell.cx(),cell.cy());
                return true;
            }
        }
        return super.keyPressed(key,scan,modifiers);
    }
}
