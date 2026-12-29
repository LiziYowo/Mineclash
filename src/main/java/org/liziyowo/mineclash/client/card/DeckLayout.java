package org.liziyowo.mineclash.client.card;

/** GUI-scaled coordinates, shared by hit testing and rendering. Valid down to 320 x 240. */
final class DeckLayout {
    record Box(int x, int y, int w, int h) {
        int right() { return x+w; }
        int bottom() { return y+h; }
        int cx() { return x+w/2; }
        int cy() { return y+h/2; }
        boolean inside(double u,double v) { return u>=x && u<right() && v>=y && v<bottom(); }
    }

    final Box panel, library, rack, well, slots, search, source, sort, direction, reset, clear, done, close;
    final int columns, stepX, stepY, faceW, faceH, deckX, deckY, deckW, deckH;
    final boolean small;

    DeckLayout(int width,int height,int limit) {
        int pad=width<435 || height<280 ? 4 : 10;
        int w=Math.min(716,width-2*pad);
        int h=Math.min(404,height-2*pad);
        int x=(width-w)/2, y=(height-h)/2;
        panel=new Box(x,y,w,h);
        int rows=(limit+2)/3;
        small=w<470 || h<278;
        int title=small?25:32;
        int footer=small?24:29;
        int tool=small?21:26;
        int rightW=Math.clamp(Math.min(Math.round(w*.35f),(h-title-footer-20)*12/15),120,226);
        int gap=small?4:7;
        library=new Box(x+gap,y+gap,w-rightW-3*gap,h-gap*2);
        rack=new Box(library.right()+gap,y+gap,rightW,h-gap*2);
        int sy=library.y()+title, th=tool-4;
        close=new Box(rack.right()-title+2,rack.y()+4,title-8,title-8);
        direction=new Box(library.right()-th-7,sy,th,th);
        sort=new Box(direction.x()-2-(small?35:58),sy,small?35:58,th);
        source=new Box(sort.x()-2-(small?45:76),sy,small?45:76,th);
        search=new Box(library.x()+7,sy,source.x()-library.x()-10,th);
        well=new Box(library.x()+7,sy+tool+1,library.w()-18,library.bottom()-sy-tool-9);
        int target=small?42:Math.clamp(well.h()/5+7,51,65);
        columns=Math.clamp(well.w()/target,3,9);
        stepX=well.w()/columns;
        int maxWidth=Math.min(stepX-(small?10:13),51);
        int lines=Math.max(2,Math.round(well.h()/(maxWidth*1.23f+(small?18:21))));
        stepY=well.h()/lines;
        faceW=Math.min(maxWidth,(int)((stepY-17)/1.23f));
        faceH=Math.round(faceW*1.23f);
        int info=small?16:22;
        slots=new Box(rack.x()+6,rack.y()+title+info,rack.w()-12,rack.h()-title-info-footer-6);
        deckX=slots.w()/3;
        deckY=slots.h()/rows;
        deckW=Math.min(deckX-(small?9:13),Math.round((deckY-10)/1.23f));
        deckH=Math.round(deckW*1.23f);
        int bh=footer-6;
        int by=rack.bottom()-footer;
        clear=new Box(rack.x()+6,by,bh,bh);
        reset=new Box(clear.right()+3,by,bh,bh);
        done=new Box(reset.right()+4,by,rack.right()-reset.right()-10,bh);
    }

    Box entry(int i,int scroll) {
        int x=well.cx()-columns*stepX/2+(i%columns)*stepX;
        return new Box(x,well.y()+i/columns*stepY-scroll,stepX,stepY);
    }

    Box slot(int i) {
        return new Box(slots.cx()-3*deckX/2+(i%3)*deckX,slots.y()+(i/3)*deckY,deckX,deckY);
    }

    int overflow(int count) {
        return Math.max(0,((count+columns-1)/columns)*stepY-well.h());
    }
}
