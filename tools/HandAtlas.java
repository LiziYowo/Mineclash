import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

/** Pixel UI source for the nine-slice trim, 32px emblems, meter badges and tiling materials.
 * Run from the project root with JDK 21. No input files or runtime dependencies.
 */
public final class HandAtlas {
    static BufferedImage art=new BufferedImage(512,256,BufferedImage.TYPE_INT_ARGB);
    static Graphics2D g=art.createGraphics();
    static void ink(int c){g.setColor(new Color(c));}
    static void box(int c,int x,int y,int w,int h){ink(c);g.fillRect(x,y,w,h);}
    static void poly(int c,int... xy){
        int n=xy.length/2;
        int[] a=new int[n],b=new int[n];
        for(int i=0;i<n;i++){a[i]=xy[i*2];b[i]=xy[i*2+1];}
        ink(c);g.fillPolygon(a,b,n);
    }
    static void bevel(int i,int top,int mid,int shade,int edge,int rim,int core){
        int x=i*64;g.translate(x,0);
        for(int y=0;y<64;y++)for(int u=0;u<64;u++){
            int a=Math.min(u,63-u),b=Math.min(y,63-y);
            if(a+b<7)continue;
            int d=Math.min(Math.min(a,b),(a+b-6)*2/3);
            boolean vertical=a<b;
            int c=switch(d){
                case 0,1 -> 0x090f1c;
                case 2 -> y<32||u<4 ? edge : 0x132135;
                case 3,4,5 -> vertical ? (u<32?mid:shade) : y<32?top:shade;
                case 6 -> shade;
                case 7 -> rim;
                case 8 -> 0x101624;
                case 9 -> rim;
                case 10 -> y<32?shade:mid;
                case 11 -> y<32?shade:core;
                default -> core;
            };
            art.setRGB(x+u,y,c|0xff000000);
        }
        g.translate(-x,0);
    }
    static void diamond(int a,int b,int c,int d){
        poly(0x100f24,16,0,32,16,16,32,0,16);
        poly(c,16,2,30,16,16,30,2,16);
        poly(a,16,2,16,16,2,16);poly(b,16,2,30,16,16,16);
        poly(d,16,16,30,16,16,30);
        poly(b,16,6,26,16,16,26,6,16);
        poly(a,16,6,26,16,6,16);poly(c,16,13,20,17,16,21,12,17);
    }
    // Cost figures sit inside the gem, independent of installed font resource packs.
    static final int[][] DIGITS={
        {14,27,27,27,27,27,14}, {4,12,28,12,12,12,30},
        {30,3,3,14,24,24,31}, {30,3,3,14,3,3,30},
        {3,7,15,27,31,3,3}, {31,24,24,30,3,3,30},
        {15,24,24,30,27,27,14},{31,3,3,6,6,12,12},
        {14,27,27,14,27,27,14},{14,27,27,15,3,3,30},
        {0,0,0,0,0,0,0},{14,27,3,6,12,0,12}
    };
    static void costs(){
        var pen=art.createGraphics();
        for(int row=0;row<2;row++) for(int n=0;n<12;n++){
            int x0=128+n*32,y0=144+row*32;
            int v=row==0?64:96;
            pen.drawImage(art,x0,y0,x0+32,y0+32,0,v,32,v+32,null);
            for(int pass=0;pass<3;pass++){
                int outline=pass==0?2:pass==1?1:0;
                for(int i=0;i<(n==10?2:1);i++){
                    int glyph=n==10?1-i:n;
                    int ox=x0+(n==10?6+10*i:11),oy=y0+11;
                    int scaleX=n==10&&glyph==1?1:2;
                    if(n==10&&glyph==1)ox+=2;
                    for(int y=0;y<7;y++)for(int x=0;x<5;x++)if((DIGITS[glyph][y]&(16>>x))!=0){
                        int ink=pass==0?0x230f35:pass==1?0x4f1657:row==1?0xffcccc:y<5?0xffffff:0xfce5ff;
                        pen.setColor(new Color(ink));
                        pen.fillRect(ox+x*scaleX-outline,oy+y*2-outline+(pass==0?1:0),
                                   scaleX+outline*2,2+outline*2);
                    }
                }
            }
        }
        pen.dispose();
    }
    static int icon=-1;
    static void next(){
        if(icon>=0)g.translate(-(icon%16)*32,-64-(icon/16)*32);
        ++icon;g.translate((icon%16)*32,64+(icon/16)*32);
    }
    static void gem(int... cs){
        poly(0x190e2e,14,0,19,0,30,15,30,24,23,31,10,31,2,24,2,15);
        poly(cs[0],16,1,28,16,28,23,22,29,10,29,4,23,4,16);
        poly(cs[1],16,2,27,16,24,23,11,26,5,20,6,15);
        poly(cs[2],16,3,21,13,18,20,6,19,7,14);
        poly(cs[3],16,3,11,16,6,19,7,14);poly(cs[0],16,4,26,17,21,15);
        box(cs[3],8,14,3,4);box(0xfffbff,10,11,3,4);
        box(cs[2],12,26,8,2);
    }
    static void crown(){
        poly(0x412212,0,6,9,12,16,1,23,12,32,6,27,29,5,29);
        poly(0xbb671d,2,9,10,14,16,3,22,14,30,9,26,27,6,27);
        poly(0xffc735,2,9,10,14,16,3,22,14,30,9,26,22,6,22);
        poly(0xffef8d,2,9,10,14,16,3,16,19,5,19);
        poly(0xffffce,16,4,19,11,16,10,13,13);
        box(0xffe87b,6,23,20,2);box(0xfff9d6,6,23,8,2);
        poly(0x772347,16,14,20,18,16,22,12,18);poly(0xff4b79,16,15,19,18,13,18);
    }
    static void cross(int c,int width,int x,int y){
        box(c,x-width/2,y-10,width,20);box(c,x-10,y-width/2,20,width);
    }
    public static void main(String[] args)throws IOException{
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_OFF);
        bevel(0,0x728daa,0x445c7a,0x253345,0xb0d9ed,0x785236,0x132940);
        bevel(1,0x0b1424,0x26384d,0x314b66,0x243449,0x101d31,0x0a182c);
        bevel(2,0x58c1ff,0x2993dd,0x134181,0xa8e9ff,0x2365a5,0x174985);
        bevel(3,0xffdf7d,0xe5a742,0x87401e,0xfffaaf,0xffc448,0x63371c);
        bevel(4,0x476581,0x364e68,0x152237,0x7290a4,0x243852,0x1b3049);
        bevel(5,0xce9556,0x99532e,0x5f2c20,0xffdf88,0x482722,0x613320);
        bevel(6,0xe49dff,0x9c59db,0x52228e,0xffd4fb,0x9f55d2,0x402362);
        bevel(7,0x99f197,0x64be66,0x1b563d,0xe0ffa5,0x44a665,0x236039);

        next();gem(0x79148e,0xe128c1,0xff6be0,0xffcaef);
        next();
        poly(0x4c151e,1,7,6,2,12,2,16,6,20,2,26,2,31,7,31,16,16,31,1,16);
        poly(0xa61d37,3,8,7,4,12,4,16,8,20,4,25,4,29,8,29,15,16,28,3,15);
        poly(0xf23c49,3,8,7,4,12,4,16,8,20,4,25,4,27,8,25,15,14,24,3,14);
        poly(0xff7966,4,8,7,4,12,4,16,8,20,4,24,4,15,16,5,16);
        box(0xfff1dc,7,6,6,3);box(0xffb299,5,9,3,4);
        next();
        poly(0x462723,0,22,6,21,16,10,21,15,11,25,11,31,3,31,0,28);
        poly(0xffdc9c,2,24,7,23,13,17,15,19,9,26,9,29,4,29,2,27);
        box(0xfff9dc,2,24,4,3);
        poly(0x481e1d,6,12,16,1,26,1,31,6,31,16,21,25,13,25,6,19);
        poly(0x9d3e2a,8,13,17,3,26,3,29,7,29,15,20,23,13,23,8,18);
        poly(0xed823a,8,13,17,3,25,3,26,11,16,20,8,17);
        poly(0xffd669,8,13,17,3,25,3,18,7,11,17);
        box(0xffefb5,18,4,6,3);box(0xc35328,16,11,4,4);
        next();
        poly(0x0a1932,1,6,9,1,15,7,18,7,23,1,31,6,31,18,27,18,27,30,5,30,5,18,1,18);
        poly(0x77a6bf,3,7,9,3,15,9,18,9,23,3,29,7,29,16,25,16,25,28,7,28,7,16,3,16);
        poly(0xc5e8fd,3,7,9,3,15,9,18,9,23,3,29,7,25,17,7,21);
        box(0xffffff,4,7,7,3);box(0x426fa2,8,23,16,3);
        next();
        poly(0x173760,7,2,23,2,30,9,30,23,24,30,8,30,2,24,2,8);
        poly(0x39aded,8,4,22,4,28,10,28,22,22,28,10,28,4,22,4,10);
        box(0xb2fbff,8,5,15,4);box(0xffffff,6,9,5,5);box(0x266dc6,11,21,14,4);
        next();diamond(0xffadff,0xe54df3,0x73229f,0x360b60);
        next();diamond(0xbffffc,0x65c1ff,0x9479f9,0xeb8bed);
        next();crown();
        next();
        box(0x291b26,2,2,28,28);box(0x914c25,4,3,24,24);box(0xfbc75c,6,3,3,22);
        box(0xfad58e,5,24,24,4);box(0xfff6cf,7,24,22,2);
        box(0x2563a2,10,6,16,16);g.translate(10,5);g.scale(.5,.5);crown();g.scale(2,2);g.translate(-10,-5);
        next();
        box(0x123261,1,5,18,25);box(0x528bee,3,7,14,21);box(0x8c4d16,10,1,20,26);
        box(0xffda68,11,2,18,24);box(0x1d65ad,13,5,14,18);g.translate(14,7);g.scale(.375,.375);crown();g.scale(1/.375,1/.375);g.translate(-14,-7);
        next();
        ink(0x17263c);g.setStroke(new BasicStroke(7));g.drawLine(17,17,28,28);g.drawOval(4,4,16,16);
        ink(0xf5d383);g.setStroke(new BasicStroke(4));g.drawLine(18,18,28,28);ink(0xe4f2ff);g.drawOval(4,4,16,16);
        next();poly(0xffe28b,16,3,29,17,21,17,21,29,11,29,11,17,3,17);box(0xfff7c9,12,13,3,14);
        next();poly(0x183323,1,17,6,12,13,18,26,3,31,8,14,29);poly(0xc7ff90,2,16,6,12,13,18,26,3,30,7,13,25);
        next();ink(0xe2efff);g.setStroke(new BasicStroke(5));g.drawLine(7,7,25,25);g.drawLine(7,25,25,7);
        next();ink(0xe7eefd);g.setStroke(new BasicStroke(4));g.drawArc(5,5,22,22,35,275);poly(0xffda5a,17,16,29,13,25,1);
        next();box(0xffdf76,5,14,22,5);
        next();gem(0x381455,0x8f3289,0xd057ab,0xf886db);
        next();gem(0x454367,0x615f85,0x8c95ad,0xc0d1ea);
        next();box(0x1a2238,7,12,18,17);ink(0x9caecd);g.setStroke(new BasicStroke(4));g.drawArc(10,3,12,17,0,180);
        box(0xe2d4a6,8,13,16,13);box(0x705227,14,15,4,8);
        next();poly(0xffcd42,16,0,21,10,32,12,24,19,26,31,16,26,6,31,8,19,0,12,11,10);
        next();cross(0x3c5677,6,16,16);cross(0x91adcc,3,16,15);
        next();box(0x3c2017,1,9,30,21);box(0xb3773c,3,6,26,21);box(0x84411f,3,14,26,11);
        for(int u:new int[]{4,23})box(0xffc25a,u,6,5,21);
        box(0xffdd76,1,11,30,3);box(0x48274c,12,10,8,9);box(0xffd260,14,12,4,5);
        next();poly(0xf6cf65,16,2,29,10,29,22,16,30,3,22,3,10);poly(0x7150bc,16,5,26,11,26,21,16,27,6,21,6,11);box(0xe6c9ff,12,10,8,10);
        next();poly(0x102640,0,14,14,14,29,0,32,3,19,17,19,32,12,32,12,20,0,20);poly(0xe5f6ff,12,14,28,0,31,3,16,19);
        next();box(0x153254,2,3,28,26);box(0xe1b05b,4,4,24,22);box(0xb46b35,7,7,18,16);box(0xffdd85,8,9,4,12);
        g.dispose();
        // Two repeating 32-pixel tile patterns: dark oak and quilted blue cloth.
        for(int y=0;y<64;y++)for(int x=0;x<64;x++){
            int seam=y%16, d=seam<2?-19:seam==2?15:seam==14?5:seam==15?-7:((x/9+y*41)%7)-3;
            int grain=(x/21+y/3)%4;
            if(seam>3&&seam<14&&grain==1)d-=6;
            art.setRGB(x,144+y,new Color(94+d,55+(int)(d*.72),36+(int)(d*.55)).getRGB());
            int r=(Math.abs((x%32)-16)+Math.abs((y%32)-16));
            int z=r==16||r==17?7:r==15?-7:r>17?0:3;
            art.setRGB(x+64,144+y,new Color(16+z,43+z,72+z).getRGB());
        }
        costs();
        File dst=new File(args.length==0 ? "src/main/resources/assets/mineclash/textures/gui/hand/trim.png" : args[0]);
        dst.getAbsoluteFile().getParentFile().mkdirs();
        ImageIO.write(art,"png",dst);
    }
}
