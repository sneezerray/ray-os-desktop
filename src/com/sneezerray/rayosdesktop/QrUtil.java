package com.sneezerray.rayosdesktop;

import android.graphics.Bitmap;
import android.graphics.Color;

public final class QrUtil {
    private QrUtil() {}
    // Minimal QR-like fallback is not acceptable; use simple QR encoder via zxing-core-less algorithm is large.
    // Implement tiny QR Code generator for byte mode version 3-L/4-L enough for URL. For reliability, fallback to a generated data matrix-like is bad.
    // Instead use Google Chart API is external; not offline. We'll implement a compact QR encoder.
    public static Bitmap make(String text, int size) {
        try {
            boolean[][] m = QrCode.encodeText(text, QrCode.Ecc.MEDIUM);
            int n = m.length, scale = Math.max(1, size / n), margin=2, dim=(n+margin*2)*scale;
            Bitmap b = Bitmap.createBitmap(dim, dim, Bitmap.Config.ARGB_8888);
            for(int y=0;y<dim;y++) for(int x=0;x<dim;x++) b.setPixel(x,y,Color.WHITE);
            for(int y=0;y<n;y++) for(int x=0;x<n;x++) if(m[y][x]) for(int dy=0;dy<scale;dy++) for(int dx=0;dx<scale;dx++) b.setPixel((x+margin)*scale+dx,(y+margin)*scale+dy,Color.BLACK);
            return Bitmap.createScaledBitmap(b,size,size,false);
        } catch (Throwable t) {
            Bitmap b = Bitmap.createBitmap(size,size,Bitmap.Config.ARGB_8888); b.eraseColor(Color.WHITE); return b;
        }
    }
}
