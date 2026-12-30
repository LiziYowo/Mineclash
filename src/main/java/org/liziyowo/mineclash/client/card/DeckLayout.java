package org.liziyowo.mineclash.client.card;

/** A pinned deck above a separately scrolling collection. Rendering and pointer hits share these boxes. */
final class DeckLayout {
    record Box(int x, int y, int w, int h) {
        int right() { return x+w; }
        int bottom() { return y+h; }
        int cx() { return x+w/2; }
        int cy() { return y+h/2; }
        boolean inside(double u,double v) { return u>=x && u<right() && v>=y && v<bottom(); }
    }

    final Box panel, library, rack, well, slots, header, toolbar;
    final Box search, source, sort, direction, undo, reset, clear, done;
    final int columns, stepX, stepY, faceW, faceH, deckX, deckY, deckW, deckH, deckColumns, visibleRows;
    final boolean small, wide;

    DeckLayout(int width,int height,int limit) {
        int pad=width<420 || height<275?4:Math.clamp(height/36,7,18);
        int h=Math.min(442,height-2*pad);
        int w=Math.min(width-2*pad,Math.clamp((h*29)/17,438,672));
        int x=(width-w)/2, y=(height-h)/2;
        panel=new Box(x,y,w,h);
        small=w<437 || h<278;
        wide=w>=389;
        int side=small?8:12;
        int controls=small?18:22, topH=controls+(small?6:10);
        int inset=small?5:6;
        header=new Box(x+inset,y+inset,w-2*inset,topH);
        int by=header.cy()-controls/2;
        done=new Box(header.right()-5-(small?39:62),by,small?39:62,controls);
        clear=new Box(done.x()-controls-5,by,controls,controls);
        reset=new Box(clear.x()-controls-2,by,controls,controls);
        undo=new Box(reset.x()-controls-2,by,controls,controls);

        // One horizontal row is the identity of the current nine-slot hand.
        // Allow a second row only if future rules actually add more slots.
        int rows=(Math.max(limit,1)+8)/9;
        deckColumns=(Math.max(limit,1)+rows-1)/rows;
        deckX=(w-2*side-4)/deckColumns;
        int allowance=rows==1 ? (small?Math.max(48,h/5):Math.min(93,h/4))
                : Math.max(33,(h-topH-117)/rows);
        deckW=Math.min(56,Math.min(deckX-(small?7:12),(int)((allowance-15)/1.23)));
        deckH=Math.round(deckW*1.23f);
        deckY=deckH+(small?15:19);
        int railY=header.bottom()+1;
        slots=new Box(x+side,railY,w-2*side,deckY*rows);
        rack=new Box(x+inset,header.y(),w-2*inset,slots.bottom()-header.y()+3);

        int barH=controls+(small?8:12);
        library=new Box(header.x(),rack.bottom(),header.w(),panel.bottom()-inset-rack.bottom());
        toolbar=new Box(header.x(),library.y(),header.w(),barH);
        int ty=toolbar.cy()-controls/2;
        direction=new Box(toolbar.right()-6-controls,ty,controls,controls);
        sort=new Box(direction.x()-2-(small?32:47),ty,small?32:47,controls);
        int tabWidth=w>=500 ? Math.min(208,w/3) : wide ? 148 : 92;
        int left=toolbar.x()+(small?91:116);
        source=new Box(left,ty,tabWidth,controls);
        search=new Box(source.right()+5,ty,sort.x()-source.right()-8,controls);
        well=new Box(x+side,toolbar.bottom()+1,w-side*2-4,library.bottom()-toolbar.bottom()-5);
        columns=wide?9:Math.clamp(well.w()/49,5,9);
        stepX=well.w()/columns;
        int maxWidth=Math.min(stepX-(small?10:12),55);
        int desired=Math.round(maxWidth*1.23f)+(small?17:21);
        visibleRows=Math.max(well.h()>=103?2:1,(well.h()+desired/3)/desired);
        stepY=well.h()/visibleRows;
        faceW=Math.min(maxWidth,Math.max(16,(int)((stepY-18)/1.23)));
        faceH=Math.round(faceW*1.23f);
    }

    Box entry(int i,int scroll) {
        int x=well.cx()-columns*stepX/2+(i%columns)*stepX;
        return new Box(x,well.y()+i/columns*stepY-scroll,stepX,stepY);
    }

    Box slot(int i) {
        return new Box(slots.cx()-deckColumns*deckX/2+(i%deckColumns)*deckX,
                slots.y()+(i/deckColumns)*deckY,deckX,deckY);
    }

    boolean tabs(int count) { return count==3; }

    Box tab(int index) {
        int first=Math.max(28,source.w()/5);
        int second=(source.w()-first)/2;
        int offset=index==0?0:index==1?first:first+second;
        int span=index==0?first:index==1?second:source.w()-offset;
        return new Box(source.x()+offset,source.y(),span,source.h());
    }

    int overflow(int count) {
        return Math.max(0,((count+columns-1)/columns)*stepY-well.h());
    }
}
