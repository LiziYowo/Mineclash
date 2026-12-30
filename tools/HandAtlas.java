import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import javax.imageio.ImageIO;

/** Pixel UI source for the nine-slice trim, 32px emblems, meter badges and tiling materials.
 * Run from the project root with JDK 21. No input files or runtime dependencies.
 */
public final class HandAtlas {
    static BufferedImage art=new BufferedImage(512,416,BufferedImage.TYPE_INT_ARGB);
    static Graphics2D g=art.createGraphics();
    static void ink(int c){g.setColor(new Color(c));}
    static void box(int c,int x,int y,int w,int h){ink(c);g.fillRect(x,y,w,h);}
    static void poly(int c,int... xy){
        int n=xy.length/2;
        int[] a=new int[n],b=new int[n];
        for(int i=0;i<n;i++){a[i]=xy[i*2];b[i]=xy[i*2+1];}
        ink(c);g.fillPolygon(a,b,n);
    }
    private static int tint(int hex, int lift) {
        int red = Math.clamp((hex >>> 16 & 255) + lift, 0, 255);
        int green = Math.clamp((hex >>> 8 & 255) + lift, 0, 255);
        int blue = Math.clamp((hex & 255) + lift, 0, 255);
        return red << 16 | green << 8 | blue;
    }

    private static void pixel(int x, int y, int rgb) {
        art.setRGB(x, y, 0xff000000 | rgb);
    }

    // Angled cut-ins on the corners. The middle stretch of each nine-slice is quiet.
    private static void bevel(int index, int top, int mid, int shade, int edge, int rim, int core) {
        for (int y=0; y<64; y++) for (int x=0; x<64; x++) {
            int u = Math.min(x,63-x), v = Math.min(y,63-y);
            int d = Math.min(Math.min(u,v), (u+v-7)*2/3);
            if (u+v<7) continue;
            boolean upper = u>=v ? y<32 : x<32;
            int c;
            if (index==0 || index==5) {
                c = switch (d) {
                    case 0,1 -> 0x0c101d;
                    case 2 -> upper ? edge : shade;
                    case 3,4 -> upper ? top : mid;
                    case 5 -> upper ? mid : shade;
                    case 6,7 -> shade;
                    case 8 -> rim;
                    case 9 -> upper ? 0x0e1221 : mid;
                    default -> core;
                };
            } else if (index==1) {
                c = d<2 ? (upper?0x060d1c:0x3d6080) : d<4 ? 0x091426 : d<6 ? 0x0e1e32 : core;
            } else {
                c = switch (d) {
                    case 0,1 -> 0x0a1224;
                    case 2 -> upper ? edge : shade;
                    case 3,4 -> upper ? top : mid;
                    case 5 -> upper ? mid : shade;
                    default -> y<10 ? tint(core,10) : y<30 ? tint(core,4) : y<56 ? core : shade;
                };
            }
            pixel(index*64+x,y,c);
        }
    }

    // The reference has a swept tip above the right shoulder. Each row describes
    // the left-inclusive, right-exclusive contour, not a horizontal stretch of a gem.
    private static void drop(int ink, int shade, int pool, int mid, int light, int glint) {
        int[] lo={21,17,14,12,11,9,8,7,6,5,5,4,4,3,3,3,2,2,2,2,2,2,2,3,3,4,5,6,7,8,10,12};
        int[] hi={25,25,25,25,25,25,26,26,26,27,27,27,28,28,28,29,29,29,29,29,29,29,29,28,28,27,26,25,24,23,21,19};
        int[] insideL={0,0,19,16,14,12,11,10,9,8,7,6,6,5,5,5,4,4,4,4,4,4,5,5,6,6,8,9,11,0,0,0};
        int[] insideR={0,0,23,23,23,23,24,24,24,25,25,25,26,26,26,27,27,27,27,27,27,26,26,25,24,24,22,21,19,0,0,0};
        for (int y=0;y<32;y++) {
            box(ink,lo[y],y,hi[y]-lo[y],1);
            for (int x=insideL[y];x<insideR[y];x++) {
                float u=x-19.6f, v=y-10.5f;
                float d=u*u+v*v*.81f;
                int rgb=d<38?light:d<110?mid:d<218?pool:shade;
                if (y>19 && x+y*.8f<31) rgb=d<199?pool:shade;
                if (y>20 && (x==insideL[y] || x==insideR[y]-1 || y==28)) rgb=mid;
                if (y<10 && x==insideR[y]-1) rgb=light;
                box(rgb,x,y,1,1);
            }
        }
        box(glint,19,9,3,4);
        box(glint,20,8,3,3);
        box(glint,22,4,1,3);
        box(light,23,7,1,2);
    }

    private static void hardware() {
        next(); // Previous edit
        poly(0x0b1d37,0,13,13,1,13,8,23,9,30,16,30,25,25,30,20,30,24,25,24,18,18,15,13,15,13,23);
        poly(0xe2f6ff,2,12,12,3,12,9,22,10,28,15,29,23,23,28,25,22,22,17,18,15,12,15,12,20);
        box(0x83c4ff,13,13,10,2);
        next(); // Bin
        box(0x321e22,4,6,24,6);
        box(0x321e22,6,9,20,21);
        box(0xffbc93,7,10,17,17);
        box(0xde7267,8,14,16,13);
        for (int i=10;i<23;i+=5) box(0x913b41,i,14,2,11);
        box(0xffc3a6,4,6,24,4);
        box(0xffedda,6,6,17,2);
        box(0xffc3a6,12,2,9,4);
        next(); diamond(0x667195,0x3d446e,0x242b58,0x12223b);
        next(); diamond(0xffedff,0xff83ff,0xb43ae7,0x572588);
        next(); // In-deck seal
        poly(0x08232a,2,8,8,2,24,2,30,8,30,24,24,30,8,30,2,24);
        poly(0x65f8bb,4,9,9,4,23,4,28,9,28,23,23,28,9,28,4,23);
        poly(0x18865c,5,12,26,8,26,22,22,26,10,26,5,22);
        poly(0xeefff4,6,16,10,12,14,16,22,8,26,12,14,24);
        next(); // Pin
        poly(0x3a2017,2,9,9,2,23,2,30,9,30,23,23,30,9,30,2,23);
        poly(0xc47b35,5,10,10,5,22,5,27,10,27,22,22,27,10,27,5,22);
        poly(0xffd268,6,11,11,6,21,6,23,10,12,23,6,20);
        box(0xfff6c1,10,8,9,4);
        next(); // Sort
        for(int i=0;i<3;i++) box(0xcce9ff,3,6+i*8,26-6*i,4);
    }
    private static void materials() {
        // Bookmatched oak planks. Only a handful of hand-picked values are used in each grain.
        int[] tones={0x814227,0x8d4b2b,0x74402a,0x804126};
        java.util.Random rand=new java.util.Random(41);
        for (int y=0;y<128;y++) for (int x=0;x<192;x++) {
            int plank=y/32, v=y%32, u=(x+plank*71)%192;
            int shade= v==0||u==0 ? -44 : v==1||u==1 ? -33 : v<4 ? 23 : v<6 ? 9 : v>28 ? -13 : 0;
            pixel(x,128+y,tint(tones[plank],shade));
        }
        for(int i=0;i<89;i++) {
            int plank=rand.nextInt(4), v=rand.nextInt(21)+6;
            int start=rand.nextInt(192),len=rand.nextInt(39)+8;
            int shade=rand.nextBoolean() ? 8 : -7;
            for(int x=start;x<start+len;x++) {
                int yy=v+(x>=start+len*2/3?1:0);
                if ((x+plank*71)%192<4) continue;
                pixel(x%192,128+plank*32+yy,tint(tones[plank],shade));
            }
        }
        // Indigo quilt. Lit threads are grouped in broad, low-contrast lozenges.
        for(int y=0;y<128;y++) for(int x=0;x<128;x++) {
            int d=Math.abs(x%64-32)+Math.abs(y%64-32);
            int c=d<=29?0x173453:d>=36?0x193858:d==30?0x1d405e:d<=32?0x122e4b:0x1b395a;
            if (d==0 || d==63) c=0x234569;
            pixel(192+x,y+128,c);
        }
        for(int y=0;y<128;y++)for(int x=0;x<192;x++) {
            int facet=((x/2+y/3)%32);
            int c=y<7?0x304c6d:y<46?0x2b4567:y<56?0x274261:y<80?0x233954:y<112?0x1e304b:0x192b45;
            if (facet<2 || facet>26) c=tint(c,3);
            pixel(320+x,128+y,c);
        }
        // Crests on the two ledgers. They never contain letters or numerals.
        g.translate(256,256);
        poly(0x171426,3,0,45,0,45,32,24,47,3,32);
        poly(0xc78131,5,2,43,2,43,31,24,44,5,31);
        poly(0xffda6b,5,2,43,2,43,8,38,27,24,42,5,30);
        poly(0x173977,8,4,40,4,40,29,24,40,8,29);
        poly(0x2969ae,10,6,38,6,38,26,24,37,10,26);
        poly(0x234882,24,6,38,6,38,26,24,37);
        g.translate(8,5);crown();g.translate(-8,-5);
        box(0xf9d688,2,0,44,3);box(0xfff3c2,5,0,31,1);
        g.translate(48,0);
        poly(0x101327,1,12,7,6,40,6,47,12,47,37,42,42,6,42,1,37);
        poly(0xcc7828,3,14,9,8,39,8,45,14,45,37,42,40,6,40,3,37);
        box(0x873f24,5,14,38,23);
        box(0xcc6728,5,17,38,16);
        for (int u:new int[]{8,35}) {
            box(0x543023,u-2,11,8,29);
            box(0xffbd42,u,10,5,29);
            box(0xfce5a1,u,10,3,26);
        }
        box(0x693121,2,19,44,7);box(0xffbc3e,2,19,44,4);box(0xffe98f,5,19,38,1);
        box(0x5b3124,16,17,16,15);box(0xffda69,17,16,14,14);
        poly(0x133762,18,23,24,17,30,23,24,29);
        poly(0x46e6ff,19,22,24,18,28,22,24,26);
        box(0xfff2c8,11,7,26,2);
        g.translate(-304,-256);
        // One small stepped corner bracket, reflected by the renderer.
        g.translate(352,256);
        poly(0x342433,0,8,8,0,32,0,24,7,14,7,7,14,7,24,0,32);
        poly(0xf6b643,1,8,8,1,29,1,24,5,13,5,5,13,5,24,1,29);
        poly(0xfff0a4,2,8,9,1,28,1,24,3,11,3,3,11,3,24,1,27);
        box(0x764022,6,6,6,6);box(0xf3be51,6,6,5,5);box(0xffffc1,6,6,3,3);
        g.translate(-352,-256);
    }

    static void rail() {
        // The hand is supported only along its bottom edge. Open sky between the cards.
        for(int y=0;y<44;y++)for(int x=0;x<128;x++) {
            int a=Math.min(x,127-x), b=Math.min(y,43-y);
            if (a+b<11) continue;
            int d=Math.min(Math.min(a,b),(a+b-10)*2/3);
            int color=d<2?0x090f21 : d<3?0x86563c : d<5?0xc8924c : d<6?0x4e2d29 :
                    y<11?0x29415b:y<17?0x1d3850:y<33?0x162840:0x0d1d31;
            if (y==2 && a>12) color=0xffdf8d;
            if (a>5 && a<14 && b>5) color=tint(color,(a%3)*8);
            pixel(x,y+256,color);
        }
        for(int y=0;y<20;y++) for(int x=0;x<128;x++) {
            int a=Math.min(x,127-x);
            if(a+Math.min(y,19-y)<6)continue;
            int c=y<2?0x251720:y<4?0xffdb86:y<6?0xbe7940:y<8?0x834323:y<13?0x4b2d26:y<16?0x8a4b2a:y<18?0xc18b56:0x211725;
            if(a<4)c=0x5a3227;
            pixel(128+x,256+y,c);
        }
        // Lightweight caption shadows, transparent at each end.
        for(int y=0;y<28;y++) for(int x=0;x<128;x++) {
            int d=Math.min(Math.min(x,127-x),24);
            int alpha=148*d/24;
            if(y<4 || y>23) alpha=alpha*2/3;
            art.setRGB(128+x,280+y,(alpha<<24)|0x081123);
        }
        // A narrow cut gemstone channel and its recess.
        for (int mode=0; mode<2;mode++) {
            int[] values=mode==0 ? new int[]{0x8e247b,0xf45ae4,0xffaff4,0xf655df,0xe537cc,0xb825ad,0x922194,0x75126b}
                                : new int[]{0x180e28,0x261536,0x37224c,0x3c214e,0x322046,0x322046,0x291637,0x251433};
            for(int x=0;x<32;x++)for (int y=0;y<16;y++){
                int c=values[y/2];
                if(mode==0 && (x+y/2>15 && x+y/2<23 || x+y/2==25))c=tint(c,11);
                if(mode==0 && x==0)c=tint(c,29);
                if(x>=30)c=tint(c,-18);
                pixel(384+mode*32+x,256+y,c);
            }
        }
        // Crest-shaped keycaps leave the whole portrait visible.
        for(int i=0;i<5;i++){
            int[] rim={0x869bbb,0xffd664,0xdf75ff,0x56e2ff,0xffc354};
            int[] bg={0x162437,0x955124,0x522564,0x125e77,0x6e4321};
            g.translate(i*36,384);
            poly(0x0b101e,0,1,36,1,36,21,28,29,8,29,0,21);
            poly(rim[i],2,3,34,3,34,20,27,27,9,27,2,20);
            poly(bg[i],4,4,32,4,32,19,26,25,10,25,4,19);
            box(tint(bg[i],16),4,4,28,8);
            g.translate(-i*36,-384);
        }
        // A fine outline and a top light. Interiors are transparent for card art.
        int[][] metals={{0x5f3825,0x352222,0x211524},{0xfffbcb,0xffd65f,0xc58329},{0xffddff,0xe274ff,0x7a31bf},
                {0xc6f9ff,0x5dd6eb,0x18678a},{0xffe797,0xffb535,0xa25d1a},{0xcdfbe7,0x56dab0,0x157a65},
                {0x7689a1,0x354861,0x121b2b},{0xf1f9ff,0x89dbff,0x3584d7}};
        for (int i=0;i<8;i++) for(int y=0;y<64;y++)for(int x=0;x<64;x++) {
            int a=Math.min(x,63-x), b=Math.min(y,63-y);
            int d=Math.min(Math.min(a,b),(a+b-7)*2/3);
            if(a+b<7 || d>=7)continue;
            int v=d<2||d>=6?0x110f1d:metals[i][d==2?0:d<5?1:2];
            if(i>0 && y>36 && d==2)v=metals[i][2];
            pixel(i*64+x,y+320,v);
        }
    }
    static void diamond(int a,int b,int c,int d){
        poly(0x100f24,16,0,32,16,16,32,0,16);
        poly(c,16,2,30,16,16,30,2,16);
        poly(a,16,2,16,16,2,16);poly(b,16,2,30,16,16,16);
        poly(d,16,16,30,16,16,30);
        poly(b,16,6,26,16,16,26,6,16);
        poly(a,16,6,26,16,6,16);poly(c,16,13,20,17,16,21,12,17);
    }
    static int icon=-1;
    static void next(){
        if(icon>=0)g.translate(-(icon%16)*32,-64-(icon/16)*32);
        ++icon;g.translate((icon%16)*32,64+(icon/16)*32);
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
        bevel(2,0x58c1ff,0x2993dd,0x134181,0xa8e9ff,0x2365a5,0x2674be);
        bevel(3,0xffdf7d,0xe5a742,0x87401e,0xfffaaf,0xffc448,0x63371c);
        bevel(4,0x476581,0x364e68,0x152237,0x7290a4,0x243852,0x1b3049);
        bevel(5,0xce9556,0x99532e,0x5f2c20,0xffdf88,0x482722,0x613320);
        bevel(6,0xe49dff,0x9c59db,0x52228e,0xffd4fb,0x9f55d2,0x402362);
        bevel(7,0x99f197,0x64be66,0x1b563d,0xe0ffa5,0x44a665,0x23834d);

        next();drop(0x50044c,0xb512af,0xde11cd,0xfc1de9,0xff69f5,0xffedff);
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
        next();drop(0x240f2a,0x5c245e,0x8a397d,0xad589e,0xc181b8,0xebb2db);
        next();drop(0x192138,0x394363,0x505c7d,0x677697,0x8e9cbd,0xc0d1ea);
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
        hardware();
        g.setTransform(new java.awt.geom.AffineTransform());
        materials();
        rail();
        for (int which=0; which<2; which++) {
            for (int v=0; v<32; v++) for (int u=0; u<32; u++) {
                int c=art.getRGB((which+1)*32+u,64+v);
                if ((c>>>24)==0) continue;
                int value=(c>>16 & 255);
                pixel(192+which*32+u,384+v,value<100 ? 0x080f1e : value>238 ? 0x31445c:0x1b283e);
                int tone=value<100?38:value<200?140:(c>>8&255)>100?255:210;
                pixel(256+which*32+u,384+v,tone*0x010101);
            }
        }
        g.dispose();
        File dst=new File(args.length==0 ? "src/main/resources/assets/mineclash/textures/gui/hand/trim.png" : args[0]);
        dst.getAbsoluteFile().getParentFile().mkdirs();
        ImageIO.write(art,"png",dst);
    }
}
