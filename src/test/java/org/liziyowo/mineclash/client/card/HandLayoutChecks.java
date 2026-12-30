package org.liziyowo.mineclash.client.card;

/** Pure coordinate tests, including the GUI scale jumps at the compact breakpoints. */
public final class HandLayoutChecks {
    private HandLayoutChecks() {}

    public static int run() {
        int checks = 0;
        for (int w : new int[]{320, 356, 426, 435, 489, 490, 534, 640, 960, 1280}) {
            for (int h : new int[]{240, 270, 280, 297, 298, 360, 540, 720}) {
                DeckLayout layout = new DeckLayout(w, h, 9);
                var bar = layout.library;
                if (layout.search.w() < 40 || layout.direction.right() > bar.right()
                        || layout.source.right() >= layout.search.x() || layout.search.right() >= layout.sort.x()
                        || layout.rack.bottom() > bar.y() || layout.done.right() > layout.rack.right()
                        || layout.done.bottom() > h || layout.panel.right() > w)
                    throw new AssertionError("Hand controls overlap at " + w + " x " + h);
                for (int i = 0; i < 9; i++) {
                    var cell = layout.slot(i);
                    if (layout.deckW < 19 || layout.deckH < 23 || cell.w() < layout.deckW + 6
                            || cell.h() < layout.deckH + 6 || cell.y() < layout.header.bottom() || cell.bottom() > layout.library.y()
                            || cell.y() != layout.slot(0).y() || cell.right()>layout.slots.right()
                            || i>0 && layout.slot(i-1).right()>cell.x()
                            || !layout.slots.inside(cell.cx(), cell.cy()))
                        throw new AssertionError("Deck slot outside rack at " + w + " x " + h + ", " + i);
                    for (int j = 0; j < i; j++)
                        if (layout.slot(j).inside(cell.cx(), cell.cy())) throw new AssertionError("Ambiguous target");
                }
                if (layout.undo.right()>=layout.reset.x() || layout.reset.right()>=layout.clear.x()
                        || layout.clear.right()>=layout.done.x() || layout.toolbar.bottom()>=layout.well.y())
                    throw new AssertionError("Controls overlap");
                if (layout.tabs(3)) for (int k=0;k<3;k++) {
                    var tab=layout.tab(k);
                    if (tab.w()<28 || !layout.source.inside(tab.cx(),tab.cy()) || k>0 && layout.tab(k-1).right()!=tab.x())
                        throw new AssertionError("Source tab unreachable");
                }
                if (layout.overflow(0) != 0 || layout.overflow(1) != 0 || layout.stepY < layout.faceH+16)
                    throw new AssertionError("Portrait label overflow");
                for (int n : new int[]{17, 55, 112}) {
                    var last = layout.entry(n-1, layout.overflow(n));
                    if (last.bottom() > layout.well.bottom() || !layout.well.inside(last.cx(),last.cy()))
                        throw new AssertionError("Missing last card at " + w + " x " + h);
                }
                checks++;
            }
        }
        for (int[] v : new int[][]{
                {960,720,3}, {1280,720,2}, {1366,768,3}, {1600,900,3}, {1920,1080,4},
                {2560,1600,6}, {2560,1440,6}, {3440,1440,6}, {3840,2160,9}, {5120,1440,6}}) {
            int width=Math.ceilDiv(v[0],v[2]), height=Math.ceilDiv(v[1],v[2]);
            for (double setting : new double[]{.7,1,1.3}) {
                float scale=CardHud.handScale(width,height,394,91,v[2],setting);
                if (!Float.isFinite(scale) || scale<.50f || scale*394>width-7 || scale*91>height*.30f+.01f)
                    throw new AssertionError("Hand overflow at "+v[0]+" x "+v[1]);
                if (setting==1 && (scale*394>width*.813f || scale*91>height*.26f))
                    throw new AssertionError("Hand too large at "+v[0]+" x "+v[1]);
                if (v[0]==2560 && v[1]==1600 && setting==1 && (scale*394/width<.58f || scale*394/width>.64f))
                    throw new AssertionError("Unexpected auto GUI scale coverage");
                checks++;
            }
        }
        return checks;
    }
}
