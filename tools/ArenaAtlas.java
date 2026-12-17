import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.nio.file.*;
import javax.imageio.ImageIO;

/**
 * 战斗标牌的可编辑矢量母版。开发者在项目根运行 java tools/ArenaAtlas.java 即可重烘。
 * 这里的坐标以等级牌中心为原点，向右、向下为正。每格 64 像素，外缘保持透明。
 * 模组只读导出的 PNG，客户端无需 AWT 或系统字体。不要把工具类放入运行时源码。
 */
public final class ArenaAtlas {
    private record Ink(int line, int shadow, int trim, int top, int bottom) {}
    private static final Ink[] SIDES = {
        new Ink(0x112846, 0x092052, 0x3656a2, 0x80c3f7, 0x63a7e8),
        new Ink(0x480f22, 0x530923, 0x951136, 0xd52954, 0xb51041),
        new Ink(0x22212d, 0x171721, 0x807c8a, 0xffffff, 0xc6c5d2)
    };
    private static final int CELL = 64, SS = 4;
    private static final BufferedImage SHEET = new BufferedImage(8*CELL, 5*CELL, BufferedImage.TYPE_INT_ARGB);
    private static final BufferedImage TILE = new BufferedImage(SS*CELL, SS*CELL, BufferedImage.TYPE_INT_ARGB);

    public static void main(String[] args) throws Exception {
        for (int row=0; row<SIDES.length; row++) {
            Ink ink = SIDES[row];
            draw(row, 0, g -> square(g, ink, false));
            draw(row, 1, g -> diamond(g, ink));
            draw(row, 2, g -> shield(g, ink, false));
            draw(row, 3, ArenaAtlas::crown);
            draw(row, 4, g -> square(g, ink, true));
            draw(row, 5, g -> shield(g, ink, true));
            draw(row, 6, g -> track(g, ink));
            draw(row, 7, g -> fill(g, box(-28,-28,56,56,1), 0xffffff));
        }
        for (int i=0; i<DIGITS.length; i++) {
            int k=i;
            draw(3+i/8, i%8, g -> numeral(g, k));
        }
        Path file = Path.of("src/main/resources/assets/mineclash/textures/gui/healthbar/arena.png");
        Files.createDirectories(file.getParent());
        ImageIO.write(SHEET, "png", file.toFile());
    }

    private static void draw(int row, int col, java.util.function.Consumer<Graphics2D> paint) {
        Graphics2D g = TILE.createGraphics();
        g.setComposite(AlphaComposite.Clear);
        g.fillRect(0, 0, TILE.getWidth(), TILE.getHeight());
        g.setComposite(AlphaComposite.SrcOver);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.scale(SS, SS);
        g.translate(32, 32);
        paint.accept(g);
        g.dispose();
        // 以覆盖率加权，透明边缘不掺黑。数字在远处缩小后仍保留墨线。
        for (int y=0; y<CELL; y++) for (int x=0; x<CELL; x++) {
            int a=0, r=0, v=0, b=0;
            for (int i=0; i<SS; i++) for (int k=0; k<SS; k++) {
                int c=TILE.getRGB(x*SS+i,y*SS+k);
                int w=c>>>24;
                a+=w; r+=w*((c>>16)&255); v+=w*((c>>8)&255); b+=w*(c&255);
            }
            if (a>0) SHEET.setRGB(col*CELL+x, row*CELL+y,
                    ((a/(SS*SS))<<24) | ((r/a)<<16) | ((v/a)<<8) | (b/a));
        }
    }

    private static RoundRectangle2D box(double x, double y, double w, double h, double r) {
        return new RoundRectangle2D.Double(x,y,w,h,r*2,r*2);
    }

    private static Path2D shape(double... xy) {
        Path2D p = new Path2D.Double();
        p.moveTo(xy[0],xy[1]);
        for (int i=2;i<xy.length;i+=2) p.lineTo(xy[i],xy[i+1]);
        p.closePath();
        return p;
    }

    private static void fill(Graphics2D g, Shape path, int color) {
        g.setColor(new Color(color));
        g.fill(path);
    }

    private static void gradient(Graphics2D g, Shape path, int high, int low) {
        var bounds=path.getBounds();
        g.setPaint(new GradientPaint(0,bounds.y,new Color(high),0,bounds.y+bounds.height,new Color(low)));
        g.fill(path);
    }

    private static void stroke(Graphics2D g, Shape path, int color, float width) {
        g.setStroke(new BasicStroke(width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.setColor(new Color(color));
        g.draw(path);
    }

    private static void square(Graphics2D g, Ink ink, boolean boosted) {
        fill(g,box(-18.4,-20,36.8,41.5,5.5),ink.shadow);
        fill(g,box(-18.2,-20.5,36.4,39,5.2),ink.line);
        fill(g,box(-16.2,-18.4,32.4,35.6,3.4),boosted ? 0xf6ad38 : ink.trim);
        gradient(g,box(-15.8,-18.1,31.6,32.8,3.2),ink.top,ink.bottom);
    }

    private static void diamond(Graphics2D g, Ink ink) {
        var rot=g.getTransform();
        g.rotate(Math.PI/4);
        var edge=box(-18.4,-18.4,36.8,36.8,4.7);
        g.translate(1,1);
        fill(g,edge,0x613325);
        g.translate(-1,-1);
        fill(g,edge,0x924921);
        g.setTransform(rot);
        Shape rim=AffineTransform.getRotateInstance(Math.PI/4)
                .createTransformedShape(box(-17.4,-17.4,34.8,34.8,4.2));
        gradient(g,rim,0xffed97,0xd48538);
        Shape core=AffineTransform.getRotateInstance(Math.PI/4)
                .createTransformedShape(box(-15.2,-15.2,30.4,30.4,3.2));
        gradient(g,core,ink.top,ink.trim);
    }

    private static void shield(Graphics2D g, Ink ink, boolean evolved) {
        Shape rim=shape(-21,-21,-11,-21,0,-27,11,-21,21,-21,21,16,0,28,-21,16);
        g.translate(0,1.5);
        stroke(g,rim,ink.shadow,3.5f);
        g.translate(0,-1.5);
        fill(g,rim,ink.trim);
        stroke(g,rim,ink.line,3f);
        Shape face=shape(-17.4,-17.6,-9.5,-17.6,0,-22,9.5,-17.6,17.4,-17.6,17.4,13,0,23,-17.4,13);
        gradient(g,face,ink.top,ink.bottom);
        if (evolved) stroke(g,rim,0xf6b04d,2.3f);
    }

    private static void crown(Graphics2D g) {
        Shape cap=shape(-21,-2,-9,-2,-1,-10,1,-10,9,-2,21,-2,19,9,-19,9);
        stroke(g,cap,0x42240d,4.6f);
        gradient(g,cap,0xffeb73,0xfabb2f);
        fill(g,shape(-19,5,19,5,19,9,-19,9),0xf8d655);
    }

    private static void track(Graphics2D g, Ink ink) {
        fill(g,box(-24,-10,48,20,4.7),ink.shadow);
        fill(g,box(-24,-10,48,18.3,4.4),ink.line);
        fill(g,box(-21.2,-7.5,42.4,12.8,2.4),0x424d70);
    }
    // 10 个手绘字形。字高 26，个位与十位共用笔画。内孔使用 even-odd 规则。
    // 每个数组都是一个闭合轮廓，起点为字形左上角。1 的底部特意不画横杠。
    private static final double[][][] DIGITS = {
        {{2,1,11,0,14,2,14,23,12,26,3,26,0,24,0,4}, {5.6,5.6,8.5,5.5,8.4,20.4,5.6,20.6}},
        {{0,2,10.2,0,9.5,26,2.8,26,3.1,7.2,0,7.7}},
        {{0,2,11,0,13.5,2,13.5,11.7,5.7,19.6,13.8,19.4,13.6,26,0,26,0,17.7,7.5,9.8,7.5,6,0,7.1}},
        {{0,1.5,11.6,0,13.6,1.6,13.6,10.4,11.1,12.3,13.9,13.8,13.9,23.8,11,26,0,26,0,20.5,8,20.5,8,15.4,2,15.6,2,10.5,7.9,10.2,7.9,5.7,0,7}},
        {{5,1,10.9,0,5.8,15.6,8.7,15.6,8.8,9.2,14.1,9,14.1,15.6,16,15.6,16,21,14,21,14,26,8.5,26,8.5,21.2,0,21.2,0,15}},
        {{0,1,13.3,0,13,5.9,5.6,6.1,5.6,10.2,11,9.5,13.8,11.7,13.8,23.4,11.4,26,0,26,0,20.4,7.9,20.4,7.9,15.3,.3,15.7}},
        {{2.6,1,13,0,12.8,5.6,5.6,6.2,5.6,10.5,11.5,9.6,14,11.6,14,23.6,11.6,26,2.5,26,0,23.4,0,3.5},{5.6,15.2,8.5,15,8.5,20.9,5.6,21}},
        {{0,1.2,13.8,0,13.8,5.8,8.2,26,1.5,26,7.5,6,0,6.9}},
        {{2.2,1,11.8,0,13.7,2.1,13.7,10.6,11.5,12.6,14.1,14.6,14.1,23.7,11.4,26,2.6,26,0,24,0,14.5,2.2,12.8,.2,10.8,.2,3.2},{5.4,5.5,8.5,5.3,8.5,10.2,5.4,10.3},{5.5,15.2,8.5,15.2,8.5,21,5.5,21}},
        {{2,.8,11.6,0,14,2,14,23.5,11.7,26,.9,26,1.1,20.5,8.4,20.5,8.4,15.8,2.6,16.3,0,14,0,3.1},{5.5,5.6,8.5,5.4,8.5,11,5.5,11.1}}
    };

    private static void numeral(Graphics2D g, int number) {
        var glyph=new Path2D.Double(Path2D.WIND_EVEN_ODD);
        for (double[] outline:DIGITS[number]) glyph.append(shape(outline),false);
        g.translate(-glyph.getBounds2D().getCenterX(),-14);
        g.translate(0,2);
        stroke(g,glyph,0x0c1b31,4.5f);
        g.translate(0,-2);
        stroke(g,glyph,0x102039,3.6f);
        gradient(g,glyph,0xffffff,0xf5faff);
    }
}
