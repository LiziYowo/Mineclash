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
                if (layout.search.w() < 42 || layout.direction.right() > bar.right()
                        || layout.search.right() >= layout.source.x() || layout.source.right() >= layout.sort.x()
                        || bar.right() >= layout.rack.x() || layout.done.right() >= layout.rack.right()
                        || layout.done.bottom() > h || layout.panel.right() > w)
                    throw new AssertionError("Hand controls overlap at " + w + " x " + h);
                for (int i = 0; i < 9; i++) {
                    var cell = layout.slot(i);
                    if (layout.deckW < 19 || layout.deckH < 23 || cell.w() < layout.deckW + 6
                            || cell.h() < layout.deckH + 6 || cell.bottom() > layout.clear.y()
                            || !layout.slots.inside(cell.cx(), cell.cy()))
                        throw new AssertionError("Deck slot outside rack at " + w + " x " + h + ", " + i);
                    for (int j = 0; j < i; j++)
                        if (layout.slot(j).inside(cell.cx(), cell.cy())) throw new AssertionError("Ambiguous target");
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
        return checks;
    }
}
