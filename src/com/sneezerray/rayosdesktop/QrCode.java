package com.sneezerray.rayosdesktop;
import java.util.*;
public final class QrCode {
    public enum Ecc { LOW, MEDIUM, QUARTILE, HIGH }
    public static boolean[][] encodeText(String text, Ecc ecl) {
        Objects.requireNonNull(text); Objects.requireNonNull(ecl);
        List<int[]> segs = QrSegment.makeSegments(text);
        return encodeSegments(segs, ecl, 1, 10, -1, true);
    }
    public static boolean[][] encodeSegments(List<int[]> segs, Ecc ecl, int minVer, int maxVer, int mask, boolean boostEcl) {
        int version, dataUsedBits;
        for (version = minVer; ; version++) {
            int dataCapacityBits = getNumDataCodewords(version, ecl) * 8;
            dataUsedBits = QrSegment.getTotalBits(segs, version);
            if (dataUsedBits <= dataCapacityBits) break;
            if (version >= maxVer) throw new IllegalArgumentException("Data too long");
        }
        
        int dataCapacityBits = getNumDataCodewords(version, ecl) * 8;
        BitBuffer bb = new BitBuffer();
        for (int[] seg : segs) { bb.appendBits(seg[0], 4); bb.appendBits(seg[1], QrSegment.numCharCountBits(seg[0], version)); for (int i=2;i<seg.length;i++) bb.appendBits(seg[i], seg[0]==4?8:seg[i]); }
        bb.appendBits(0, 4);
        bb.appendBits(0, Math.min(4, dataCapacityBits - bb.bitLength()));
        bb.appendBits(0, (8 - bb.bitLength() % 8) % 8);
        for (int pad = 0xEC; bb.bitLength() < dataCapacityBits; pad ^= 0xEC ^ 0x11) bb.appendBits(pad, 8);
        byte[] dataCodewords = bb.getBytes();
        byte[] ecc = ReedSolomon.computeDivisor(getNumErrorCorrectionCodewords(version,ecl)), blocks = interleave(version,ecl,dataCodewords,ecc.length);
        int size = version * 4 + 17;
        QrGrid grid = new QrGrid(size);
        drawFunctionPatterns(grid, version);
        drawCodewords(grid, blocks);
        if (mask < 0) mask = findBestMask(grid, ecl);
        drawFormat(grid, ecl, mask);
        applyMask(grid, mask);
        return grid.modules;
    }
    private static byte[] interleave(int ver, Ecc ecl, byte[] data, int eccPerBlock) {
        int numBlocks = getNumErrorCorrectionBlocks(ver,ecl), shortBlockLen = getNumDataCodewords(ver,ecl)/numBlocks;
        byte[][] dataBlocks = new byte[numBlocks][], eccBlocks = new byte[numBlocks][];
        for (int i=0,k=0;i<numBlocks;i++){ int len=shortBlockLen + (i < numBlocks - getNumDataCodewords(ver,ecl)%numBlocks ? 0 : 1); byte[] d=Arrays.copyOfRange(data,k,k+len); k+=len; dataBlocks[i]=d; eccBlocks[i]=ReedSolomon.computeRemainder(d, ReedSolomon.computeDivisor(eccPerBlock)); }
        BitBuffer bb=new BitBuffer();
        for(int i=0;i<dataBlocks[numBlocks-1].length;i++) for(int j=0;j<numBlocks;j++) if(i<dataBlocks[j].length) bb.appendBits(dataBlocks[j][i]&0xFF,8);
        for(int i=0;i<eccPerBlock;i++) for(int j=0;j<numBlocks;j++) bb.appendBits(eccBlocks[j][i]&0xFF,8);
        return bb.getBytes();
    }
    private static void drawFunctionPatterns(QrGrid g,int ver){ int n=g.size; for(int i=0;i<n;i++){ g.set(6,i,i%2==0); g.set(i,6,i%2==0);} drawFinder(g,3,3); drawFinder(g,n-4,3); drawFinder(g,3,n-4); for(int i=0;i<8;i++){ g.set(8,i,true); g.set(8,n-1-i,true); g.set(i,8,true); g.set(n-1-i,8,true);} g.set(8,8,true); g.set(8,n-8,true); g.set(n-8,8,true);
        int[] pos = getAlignmentPatternPositions(ver); for(int y:pos) for(int x:pos) if(!g.isFunction(x,y)) drawAlignment(g,x,y);
        if(ver>=7){ int rem=ver; for(int i=0;i<12;i++) rem=(rem<<1)^((rem>>>11)*0x1F25); int bits=ver<<12|rem; for(int i=0;i<18;i++){ boolean bit=((bits>>>i)&1)==1; g.set(n-11+i%3,i/3,bit); g.set(i/3,n-11+i%3,bit);} } }
    private static void drawFinder(QrGrid g,int cx,int cy){ for(int dy=-4;dy<=4;dy++) for(int dx=-4;dx<=4;dx++){ int x=cx+dx,y=cy+dy; if(x<0||x>=g.size||y<0||y>=g.size) continue; int dist=Math.max(Math.abs(dx),Math.abs(dy)); g.setFunction(x,y,dist!=2&&dist!=4); } }
    private static void drawAlignment(QrGrid g,int cx,int cy){ for(int dy=-2;dy<=2;dy++) for(int dx=-2;dx<=2;dx++) g.setFunction(cx+dx,cy+dy,Math.max(Math.abs(dx),Math.abs(dy))!=1); }
    private static void drawFormat(QrGrid g,Ecc ecl,int mask){ int data=ecl.ordinal()^1; data=data<<3|mask; int rem=data; for(int i=0;i<10;i++) rem=(rem<<1)^((rem>>>9)*0x537); int bits=(data<<10|rem)^0x5412; for(int i=0;i<=5;i++) g.setFunction(8,i,((bits>>>i)&1)==1); g.setFunction(8,7,((bits>>>6)&1)==1); g.setFunction(8,8,((bits>>>7)&1)==1); g.setFunction(7,8,((bits>>>8)&1)==1); for(int i=9;i<15;i++) g.setFunction(14-i,8,((bits>>>i)&1)==1);
        int n=g.size; for(int i=0;i<8;i++) g.setFunction(n-1-i,8,((bits>>>i)&1)==1); for(int i=8;i<15;i++) g.setFunction(8,n-15+i,((bits>>>i)&1)==1); g.setFunction(8,n-8,true); }
    private static void drawCodewords(QrGrid g,byte[] data){ int n=g.size, i=0; for(int right=n-1; right>=1; right-=2){ if(right==6) right=5; for(int vert=0; vert<n; vert++){ for(int j=0;j<2;j++){ int x=right-j; boolean upward=((right+1)&2)==0; int y=upward?n-1-vert:vert; if(g.isFunction(x,y)) continue; boolean bit=i < data.length*8 && ((data[i>>>3]>>> (7-(i&7)))&1)==1; g.set(x,y,bit); i++; } } } }
    private static void applyMask(QrGrid g,int mask){ for(int y=0;y<g.size;y++) for(int x=0;x<g.size;x++){ boolean m; switch(mask){case 0:m=(x+y)%2==0;break;case 1:m=y%2==0;break;case 2:m=x%3==0;break;case 3:m=(x+y)%3==0;break;case 4:m=(x/3+y/2)%2==0;break;case 5:m=x*y%2+x*y%3==0;break;case 6:m=(x*y%2+x*y%3)%2==0;break;default:m=((x+y)%2+x*y%3)%2==0;break;} if(m && !g.isFunction(x,y)) g.modules[y][x]=!g.modules[y][x]; } }
    private static int findBestMask(QrGrid g,Ecc ecl){ int best=-1,bestScore=Integer.MAX_VALUE; for(int m=0;m<8;m++){ QrGrid c=g.cloneGrid(); drawFormat(c,ecl,m); applyMask(c,m); int s=penalty(c); if(s<bestScore){bestScore=s;best=m;} } return best; }
    private static int penalty(QrGrid g){ int n=g.size,p=0; for(int y=0;y<n;y++){ boolean runColor=false; int runX=0; for(int x=0;x<n;x++){ if(g.modules[y][x]==runColor){runX++; if(runX==5)p+=3; else if(runX>5)p++;} else {runColor=g.modules[y][x];runX=1;} } } for(int x=0;x<n;x++){ boolean runColor=false; int runY=0; for(int y=0;y<n;y++){ if(g.modules[y][x]==runColor){runY++; if(runY==5)p+=3; else if(runY>5)p++;} else {runColor=g.modules[y][x];runY=1;} } } return p; }
    static int getNumDataCodewords(int ver,Ecc ecl){ return (getTotalCodewords(ver)-getNumErrorCorrectionBlocks(ver,ecl)*getNumErrorCorrectionCodewords(ver,ecl)); }
    static int getNumErrorCorrectionBlocks(int ver,Ecc ecl){ return ECC_BLOCKS[(ver-1)*4+ecl.ordinal()*1] >=0 ? 1:1; }
    static int getNumErrorCorrectionCodewords(int ver,Ecc ecl){ return ECC_CODEWORDS_PER_BLOCK[ (ver-1)*4 + ecl.ordinal() ]; }
    static int getTotalCodewords(int ver){ return TOTAL_CODEWORDS[ver]; }
    static int[] getAlignmentPatternPositions(int ver){ if(ver==1) return new int[0]; int num=(ver/7)+2, step= ver==32?26:(ver*4+num*2+1)/(num*2-2)*2; int[] r=new int[num]; for(int i=0;i<num;i++) r[i]= ver*4+10 - step*(num-1-i); r[0]=6; return r; }
    private static final int[] TOTAL_CODEWORDS = {0,26,44,70,100,134,172,196,242,292,346,404,466,532,581,655,733,815,901,991,1085,1156,1258,1364,1474,1588,1706,1828,1921,2051,2185,2323,2465,2611,2761,2876,3034,3196,3362,3532,3706};
    private static final int[] ECC_CODEWORDS_PER_BLOCK = {
            7,10,13,17,10,16,22,28,15,26,18,22,20,18,26,16,24,24,20,24,28,28,18,28,20,26,30,28,24,28,26,26,22,24,28,30,24,28,30,28,26,28,30,28,24,28,30,28,24,28,30,28,26,28,28,30,24,28,30,30,24,28,30,30,28,28,30,28,28,28,30,28,28,26,30,28,28,28,28,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30,28,28,30,30
    };
    private static final int[] ECC_BLOCKS = new int[160];
    static final class BitBuffer { private java.util.BitSet data=new java.util.BitSet(); private int len=0; void appendBits(int val,int n){ for(int i=n-1;i>=0;i--,len++) data.set(len, ((val>>>i)&1)==1); } int bitLength(){return len;} byte[] getBytes(){ byte[] b=new byte[(len+7)/8]; for(int i=0;i<len;i++) if(data.get(i)) b[i>>>3]|=1<<(7-(i&7)); return b; } }
    static final class QrGrid { final int size; final boolean[][] modules, isFunc; QrGrid(int s){size=s;modules=new boolean[s][s];isFunc=new boolean[s][s];} void set(int x,int y,boolean v){modules[y][x]=v;} void setFunction(int x,int y,boolean v){modules[y][x]=v;isFunc[y][x]=true;} boolean isFunction(int x,int y){return isFunc[y][x];} QrGrid cloneGrid(){ QrGrid g=new QrGrid(size); for(int y=0;y<size;y++){g.modules[y]=modules[y].clone(); g.isFunc[y]=isFunc[y].clone();} return g; } }
}
