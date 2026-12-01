package com.sneezerray.rayosdesktop;
import java.util.*;
public final class QrSegment {
    static List<int[]> makeSegments(String text){
        List<int[]> segs = new ArrayList<>();
        byte[] data;
        try { data = text.getBytes("UTF-8"); } catch(Exception e){ data = text.getBytes(); }
        int[] seg = new int[2+data.length]; seg[0]=4; seg[1]=data.length; for(int i=0;i<data.length;i++) seg[2+i]=data[i]&0xFF;
        segs.add(seg); return segs;
    }
    static int getTotalBits(List<int[]> segs, int version){ int sum=0; for(int[] seg:segs){ sum+=4; sum+=numCharCountBits(seg[0],version); sum+=seg[0]==4?seg[1]*8:seg[1]; } return sum; }
    static int numCharCountBits(int mode, int ver){ return ver<10?8:ver<27?16:16; }
}
