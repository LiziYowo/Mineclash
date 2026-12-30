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
        search=new EditBox(font,b.x()+16,b.cy()-4,Math.max(8,b.w()-29),11,text("search"));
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

    private void button(GuiGraphics g,Box b,int style,int symbol,String label,int mx,int my,String help) {
        boolean over=b.inside(mx,my);
        box(g,b,over && style==SLATE?AZURE:style);
        int dy=over?-1:0;
        int iconSize=Math.min(b.h()-5,15);
        if (symbol>=0) {
            int px=label==null?b.cx()-iconSize/2:b.x()+5;
            icon(g,symbol,px,b.cy()-iconSize/2+dy,iconSize);
        }
        if (label!=null) {
            int inset=symbol>=0?iconSize+4:0;
            centered(g,label,b.cx()+inset/2,b.cy()+dy,b.w()-inset-7,WHITE);
        }
        if (over && help!=null) tooltip(b,List.of(text(help)));
    }

    @Override public void render(GuiGraphics g,int mx,int my,float partial) {
        long now=Util.getMillis();
        float dt=Math.clamp((now-last)/1000f,0,.1f);
        last=now;
        scroll=Mth.lerp(1f-(float)Math.exp(-dt*22),scroll,destination);
        tip=null;
        Box p=ui.panel;
        g.fillGradient(0,0,width,height,0x76020c1a,0xac000510);
        g.fill(p.x()+3,p.y()+5,p.right()-2,p.bottom()+3,0x67000715);
        box(g,p,STEEL);
        drawDeck(g,mx,my,now);
        drawLibrary(g,mx,my,partial);
        begin();
        bracket(g,p.x(),p.y(),0);
        bracket(g,p.right(),p.y(),1);
        bracket(g,p.right(),p.bottom(),2);
        bracket(g,p.x(),p.bottom(),3);
        if (tip==null) hover=null;
        if (dragging && pressed!=null) {
            lifted(g,pressed.id,mx,my,ui.faceW,ui.faceH,evolution(pressed.id,slot(mx,my)));
        } else if (flying!=null) {
            float t=(now-flying.started)/245f;
            if (t>=1f || flying.slot<0 || flying.slot>=limit) flying=null;
            else {
                Box to=ui.slot(flying.slot);
                float u=1-(1-t)*(1-t)*(1-t);
                int x=(int)Mth.lerp(u,flying.x,to.cx()), y=(int)(Mth.lerp(u,flying.y,to.cy())-16*Math.sin(Math.PI*t));
                lifted(g,flying.id,x,y,ui.deckW,ui.deckH,evolution(flying.id,flying.slot));
            }
        } else if (notice!=null && now<noticeUntil) {
            String s=notice.getString();
            int w=Math.min(width-12,font.width(s)+22);
            frame(g,GOLD,(width-w)/2,ui.panel.bottom()-26,w,20);
            centered(g,s,width/2,ui.panel.bottom()-16,w-10,WHITE);
        } else if (tip!=null && now-hoverTime>470) g.renderComponentTooltip(font,tip,mx,my);
        RenderSystem.setShaderColor(1,1,1,1);
        RenderSystem.disableBlend();
    }

    private void lifted(GuiGraphics g,ResourceLocation id,int x,int y,int w,int h,boolean evo) {
        g.pose().pushPose();
        g.pose().translate(0,0,160);
        begin();
        edge(g,BRASS,x-w/2-3,y-h/2-3,w+6,h+6);
        face(g,id,evo,x-w/2,y-h/2,w,h);
        CardDefinition card=definitions.get(id);
        if (card!=null) cost(g,x-w/2-3,y-h/2-4,16,HandPartner.mirror(id)?-1:card.elixirCost(),true);
        g.pose().popPose();
    }

    private void drawLibrary(GuiGraphics g,int mx,int my,float partial) {
        Box lib=ui.library, b=ui.search, bar=ui.toolbar;
        begin();
        tiles(g,SLATE,lib.x(),lib.y(),lib.w(),lib.h());
        tiles(g,STEEL,bar.x(),bar.y(),bar.w(),bar.h());
        g.fill(bar.x(),bar.y(),bar.right(),bar.y()+1,0xff786450);
        g.fill(bar.x(),bar.y()+1,bar.right(),bar.y()+2,0xff7289a0);
        g.fill(bar.x(),bar.bottom()-2,bar.right(),bar.bottom()-1,0xff102643);
        g.fill(bar.x(),bar.bottom()-1,bar.right(),bar.bottom(),0xff28577a);
        int cy=bar.cy(), size=ui.small?16:23;
        begin();
        slice(g,bar.x()+6,cy-size/2,size,size,304,256,48,48);
        int tx=bar.x()+size+8;
        int count=source==0 && query.isBlank()?ownedCount:visible.size();
        String amount=source==0 && query.isBlank()?count+"/"+definitions.size():String.valueOf(count);
        int section=ui.source.x()-tx;
        int labelWidth=section-(ui.small?27:32)-2;
        label(g,title.getString(),tx+labelWidth/2f,cy,labelWidth,ui.small?.95f:1.15f,WHITE,0,true);
        label(g,amount,ui.source.x()-(ui.small?15:18),cy,ui.small?24:29,.93f,0xffbddaf2,0,false);
        if (ui.tabs(sources.size())) {
            box(g,ui.source,SOCKET);
            for (int i=0;i<sources.size();i++) {
                Box t=ui.tab(i);
                boolean hot=t.inside(mx,my);
                if (source==i || hot) box(g,t,source==i?AZURE:SLATE);
                String name=i==0?text("all.short").getString():mod(sources.get(i));
                if (!ui.wide && i>0) name=switch(sources.get(i)) {
                    case "mineclash" -> "MC";
                    case "clashspell", "royalespells" -> "CS";
                    default -> name;
                };
                if (!ui.wide && i>0 && hot) tooltip(t,List.of(Component.literal(mod(sources.get(i)))));
                centered(g,name,t.cx(),t.cy(),t.w()-7,source==i?WHITE:0xffc3d8ef);
                if (source==i) g.fill(t.x()+6,t.bottom()-3,t.right()-6,t.bottom()-2,0xffffd171);
            }
        } else {
            button(g,ui.source,source==0?SLATE:AZURE,-1,
                    source==0?text("all").getString():mod(sources.get(source)),mx,my,"filter");
        }
        box(g,b,search.isFocused()?AZURE:SOCKET);
        int loupe=ui.small?10:12;
        icon(g,SEARCH,b.x()+3,b.cy()-loupe/2,loupe);
        search.render(g,mx,my,partial);
        if (!query.isEmpty()) {
            begin();
            icon(g,CLOSE,b.right()-12,b.cy()-4,9);
        }
        button(g,ui.sort,SLATE,-1,text("sort."+order.name().toLowerCase(Locale.ROOT)).getString(),mx,my,"sort");
        box(g,ui.direction,ui.direction.inside(mx,my)?AZURE:SLATE);
        g.pose().pushPose();
        g.pose().translate(ui.direction.cx(),ui.direction.cy(),0);
        if (reverse) g.pose().mulPose(com.mojang.math.Axis.ZP.rotationDegrees(180));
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
            int sx=well.right()+1;
            g.fill(sx,well.y()+1,sx+4,well.bottom()-1,0xdb09172b);
            g.fill(sx,top,sx+4,top+knob,0xff425271);
            g.fill(sx,top+1,sx+3,top+knob-1,0xff91b1cc);
            g.fill(sx,top+1,sx+1,top+knob-2,0xffcee3f5);
            for (int i=-1;i<=1;i++) g.fill(sx,top+knob/2+2*i,sx+3,top+knob/2+2*i+1,0xff465c76);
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
        int w=ui.faceW,h=ui.faceH;
        int x=b.cx()-w/2;
        boolean hot=over || i==focused || replacing!=null && replacing.id.equals(id);
        int y=b.y()+Math.max(6,(b.h()-h-7)/2)-(hot?2:0);
        begin();
        if (hot) edge(g,BRASS,x-3,y-3,w+6,h+6);
        else {
            g.fill(x+2,y+4,x+w-1,y+h+2,0x72091629);
            begin();
        }
        if (!available || dragging && pressed!=null && pressed.slot<0 && id.equals(pressed.id))
            RenderSystem.setShaderColor(.42f,.48f,.61f,1f);
        face(g,id,false,x,y,w,h);
        begin();
        if (!available) icon(g,LOCK,b.cx()-7,y+h/2-7,14);
        int badge=ui.small?16:18;
        cost(g,x-4,y-4,badge,HandPartner.mirror(id)?-1:d.elixirCost(),available);
        begin();
        if (d.evolution().isPresent()) icon(g,EVO,x+w-9,y-2,12);
        if (in>=0) icon(g,IN_DECK,x+w-12,y+h-11,14);
        String caption=name(id).getString();
        if (font.width(caption)>b.w()-4) {
            int suffix=caption.lastIndexOf('（');
            if (suffix<0) suffix=caption.lastIndexOf(" (");
            if (suffix>0) caption=caption.substring(0,suffix);
        }
        centered(g,caption,b.cx(),y+h+8,b.w()-4,hot?GOLD_TEXT:0xfff0f7ff);
        if (over) cardTip(id,-1);
    }

    private void drawDeck(GuiGraphics g,int mx,int my,long now) {
        Box bar=ui.header;
        int cy=bar.cy();
        begin();
        tiles(g,STEEL,bar.x(),bar.y(),bar.w(),bar.h());
        int crest=ui.small?20:29;
        slice(g,bar.x()+5,bar.y()-2,crest,crest,256,256,48,48);
        int titleLeft=bar.x()+crest+9;
        int measure=ui.small && !ui.wide?49:106;
        int countWidth=ui.small?23:34;
        int headerSpace=ui.undo.x()-measure-titleLeft-7;
        int titleWidth=Math.min(headerSpace-countWidth,ui.small?65:110);
        boolean prompt=replacing!=null || selected>=0;
        String titleText=prompt ? (replacing!=null?text("choose_slot"):text("choose_card",selected+1)).getString()
                : text("deck").getString();
        int headingW=Math.min(prompt?headerSpace:titleWidth,Math.round(font.width(titleText)*(ui.small?1.21f:1.52f))+4);
        label(g,titleText,titleLeft+headingW/2f,cy,headingW,ui.small?1.08f:1.36f,
                prompt?0xffffe6a5:GOLD_TEXT,0,true);
        if (!prompt) {
            int cx=titleLeft+headingW+countWidth/2+3;
            label(g,draft.size()+"/"+limit,cx,cy,countWidth,1,WHITE,0,false);
        }
        double mean=draft.stream().map(definitions::get).filter(Objects::nonNull)
                .mapToInt(CardDefinition::elixirCost).average().orElse(0);
        String average=String.format(Locale.ROOT,"%.1f",mean);
        int ax=ui.undo.x()-20;
        int icon=ui.small?14:18;
        int dropX=ax-11-icon;
        begin();
        icon(g,DROP,dropX,cy-icon/2,icon);
        label(g,average,ax,cy,23,ui.small?1:1.16f,0xffffb2ef,0,true);
        if (ui.wide) {
            var avg=text("mean");
            int space=measure-icon-38;
            label(g,avg.getString(),dropX-space/2f-5,cy,space,1f,0xffcbdff3,0,false);
        }
        if (history.isEmpty()) {
            begin();
            RenderSystem.setShaderColor(.64f,.68f,.76f,.75f);
            frame(g,SLATE,ui.undo.x(),ui.undo.y(),ui.undo.w(),ui.undo.h());
            icon(g,UNDO,ui.undo.cx()-6,ui.undo.cy()-6,12);
        } else button(g,ui.undo,SLATE,UNDO,null,mx,my,"undo");
        button(g,ui.reset,SLATE,RESET,null,mx,my,"reset");
        button(g,ui.clear,now<confirmUntil?GOLD:SLATE,now<confirmUntil?CHECK:TRASH,null,mx,my,"clear");
        button(g,ui.done,GREEN,ui.small?-1:CHECK,text("close").getString(),mx,my,null);

        Box rack=ui.rack;
        int rail=ui.slots.y();
        begin();
        tiles(g,WOOD,rack.x(),rail,rack.w(),rack.bottom()-rail);
        g.fill(rack.x(),rail-1,rack.right(),rail,0xff2b1924);
        g.fill(rack.x(),rail,rack.right(),rail+1,0xfff3b655);
        g.fillGradient(rack.x(),rail+1,rack.right(),rail+10,0xc1240d11,0x002b091b);
        begin();
        strip(g,rack.x(),rack.bottom()-8,rack.w(),8,128,256,20,10);
        int at=slot(mx,my);
        for (int i=0;i<limit;i++) {
            var type=role(i);
            int emblem=emblem(type);
            Box b=ui.slot(i);
            int w=ui.deckW,h=ui.deckH,x=b.cx()-w/2,top=b.cy()-h/2-1;
            boolean target=i==at && i<=draft.size();
            boolean current=selected==i;
            int roleStyle=emblem==EVO?AMETHYST:emblem==WILD?ICE:emblem==HERO?AMBER:0;
            int frame=target||current?BRASS:roleStyle;
            int raised=target||current ? 2 : 0;
            int drawY=top-raised;
            begin();
            g.fill(x-1,top-1,x+w+1,top+h+2,0xc2251721);
            begin();
            edge(g,frame,x-3,drawY-3,w+6,h+6);
            if (i<draft.size()) {
                ResourceLocation id=draft.get(i);
                CardDefinition d=definitions.get(id);
                if (d==null) continue;
                if (flying==null || flying.slot!=i) {
                    if (dragging && pressed!=null && pressed.slot==i) RenderSystem.setShaderColor(.43f,.44f,.51f,1f);
                    face(g,id,evolution(id,i),x,drawY,w,h);
                    cost(g,x-5,drawY-5,ui.small?15:18,HandPartner.mirror(id)?-1:d.elixirCost(),true);
                }
                if (target) cardTip(id,i);
            } else {
                if (i==draft.size()) icon(g,PLUS,b.cx()-7,top+h/2-6,14);
                if (target) tooltip(i,List.of(text("slot."+type.name().toLowerCase(Locale.ROOT)),text("tooltip.slot_empty")));
            }
            begin();
            if (emblem>=0) icon(g,emblem,x+w-(ui.small?8:10),drawY-4,ui.small?11:14);
            int style=target||current?1:emblem==EVO?2:emblem==WILD?3:emblem==HERO?4:0;
            keycap(g,b.cx(),drawY+h+1,ui.small?12:14,style,i+1);
        }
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
            if (btn==1 || mx>=ui.search.right()-14) search.setValue("");
            setFocused(search);
            search.setFocused(true);
            search.mouseClicked(mx,my,btn);
            return true;
        }
        blurSearch();
        focused=-1;
        if (btn!=0 && btn!=1) return false;
        if (ui.source.inside(mx,my)) {
            if (ui.tabs(sources.size())) {
                for (int i=0;i<sources.size();i++) if (ui.tab(i).inside(mx,my)) source=i;
            } else source=Math.floorMod(source+(btn==1?-1:1),sources.size());
            refresh(true);
        } else if (ui.sort.inside(mx,my)) {
            order=Sort.values()[Math.floorMod(order.ordinal()+(btn==1?-1:1),Sort.values().length)];
            refresh(true);
        } else if (ui.direction.inside(mx,my)) {
            reverse=!reverse;
            refresh(true);
        } else if (ui.done.inside(mx,my)) {
            onClose();
        } else if (ui.undo.inside(mx,my) && btn==0) {
            if (!history.isEmpty()) change(history.removeLast(),false);
            return true;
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
