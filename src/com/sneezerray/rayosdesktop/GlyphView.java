package com.sneezerray.rayosdesktop;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

public class GlyphView extends View {
    public static final int START=1,SEARCH=2,VOLUME=3,MUTE=4,BRIGHT=5,SIGNAL=6,WIFI=7,POWER=8,GEAR=9,GRID=10,NOTIF=11,CLOSE=12,MIN=13,MAX=41,LEFT=14,RIGHT=15,TV=16,HDMI=17,AV=18,VGA=19,ANTENNA=20,PLAY=21,SCAN=22,CHECK=23,HOME=24,USER=25,INFO=26,FOLDER=27,BATTERY=28,MONITOR=29,BLUETOOTH=30,CALENDAR=31,FOLDER_APP=32,CHEVRON_UP=33,CHEVRON_DOWN=34,LOCK=35,SHIELD=36,FILE=37,TRASH=38,REFRESH=39,APPS=40;
    private int glyph = GRID;
    private int color = Theme.TXT;
    private final Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);

    public GlyphView(Context c){super(c);init();}
    public GlyphView(Context c,AttributeSet a){super(c,a);init();}
    private void init(){ fill.setStyle(Paint.Style.FILL); stroke.setStyle(Paint.Style.STROKE); stroke.setStrokeWidth(1.8f); stroke.setStrokeCap(Paint.Cap.ROUND); stroke.setStrokeJoin(Paint.Join.ROUND); }
    public GlyphView glyph(int g){ glyph=g; invalidate(); return this; }
    public GlyphView tint(int c){ color=c; fill.setColor(c); stroke.setColor(c); invalidate(); return this; }

    @Override protected void onDraw(Canvas cv){
        super.onDraw(cv);
        float s=Math.min(getWidth(),getHeight())/24f;
        cv.save(); cv.translate((getWidth()-24*s)/2f,(getHeight()-24*s)/2f); cv.scale(s,s);
        fill.setColor(color); stroke.setColor(color); drawGlyph(cv); cv.restore();
    }
    private void rect(Canvas c,float x,float y,float w,float h,float r){ c.drawRoundRect(new RectF(x,y,x+w,y+h),r,r,fill); }
    private void orect(Canvas c,float x,float y,float w,float h,float r){ c.drawRoundRect(new RectF(x,y,x+w,y+h),r,r,stroke); }
    private void line(Canvas c,float x1,float y1,float x2,float y2){ c.drawLine(x1,y1,x2,y2,stroke); }
    private void circle(Canvas c,float cx,float cy,float r){ c.drawCircle(cx,cy,r,fill); }
    private void ocircle(Canvas c,float cx,float cy,float r){ c.drawCircle(cx,cy,r,stroke); }
    private void poly(Canvas c,float[] pts){ for(int i=0;i<pts.length-2;i+=2) line(c,pts[i],pts[i+1],pts[i+2],pts[i+3]); }

    private void drawGlyph(Canvas c){
        switch(glyph){
            case START: fill.setColor(Theme.WIN_BLUE); rect(c,2,2,9.2f,9.2f,0.8f); rect(c,12.8f,2,9.2f,9.2f,0.8f); rect(c,2,12.8f,9.2f,9.2f,0.8f); rect(c,12.8f,12.8f,9.2f,9.2f,0.8f); fill.setColor(color); break;
            case SEARCH: ocircle(c,10.5f,10.5f,6.5f); line(c,15.5f,15.5f,21,21); break;
            case VOLUME: poly(c,new float[]{3,9,7,9,12,5,12,19,7,15,3,15,3,9}); c.drawArc(new RectF(14,8,20,16),-50,100,false,stroke); c.drawArc(new RectF(12,4,23,20),-50,100,false,stroke); break;
            case MUTE: poly(c,new float[]{3,9,7,9,12,5,12,19,7,15,3,15,3,9}); line(c,15,9,21,15); line(c,21,9,15,15); break;
            case BRIGHT: circle(c,12,12,4); for(int i=0;i<8;i++){ double a=i*Math.PI/4; line(c,(float)(12+6*Math.cos(a)),(float)(12+6*Math.sin(a)),(float)(12+9*Math.cos(a)),(float)(12+9*Math.sin(a))); } break;
            case SIGNAL: rect(c,3,16,3,5,1); rect(c,8,12,3,9,1); rect(c,13,8,3,13,1); rect(c,18,4,3,17,1); break;
            case WIFI: c.drawArc(new RectF(2,13,22,29),215,110,false,stroke); c.drawArc(new RectF(6,16,18,26),215,110,false,stroke); circle(c,12,21,1.6f); break;
            case POWER: c.drawArc(new RectF(4,4,20,20),130,280,false,stroke); line(c,12,2.5f,12,12); break;
            case GEAR: ocircle(c,12,12,4.5f); for(int i=0;i<8;i++){ double a=i*Math.PI/4; line(c,(float)(12+6.5*Math.cos(a)),(float)(12+6.5*Math.sin(a)),(float)(12+9*Math.cos(a)),(float)(12+9*Math.sin(a))); } circle(c,12,12,2); break;
            case GRID: rect(c,3,3,7,7,1); rect(c,14,3,7,7,1); rect(c,3,14,7,7,1); rect(c,14,14,7,7,1); break;
            case NOTIF: orect(c,4,4,16,16,3); line(c,8,9,16,9); line(c,8,12,16,12); line(c,8,15,13,15); break;
            case CLOSE: line(c,5,5,19,19); line(c,19,5,5,19); break;
            case MIN: line(c,5,12,19,12); break;
            case MAX: orect(c,5,5,14,14,1); break;
            case LEFT: poly(c,new float[]{15,5,8,12,15,19}); break;
            case RIGHT: poly(c,new float[]{9,5,16,12,9,19}); break;
            case TV: orect(c,2,4,20,13,2); line(c,12,17,12,20); line(c,7,20,17,20); break;
            case MONITOR: orect(c,2,3,20,14,2); line(c,12,17,12,20); line(c,8,20,16,20); break;
            case PLAY: poly(c,new float[]{7,4,20,12,7,20,7,4}); break;
            case CHECK: poly(c,new float[]{4,12,10,18,20,6}); break;
            case HOME: poly(c,new float[]{3,11,12,3,21,11}); orect(c,6,11,12,10,1); break;
            case USER: circle(c,12,8,4); c.drawArc(new RectF(4,13,20,26),180,180,false,stroke); break;
            case INFO: ocircle(c,12,12,9); circle(c,12,8,1.2f); line(c,12,11,12,17); break;
            case FOLDER: poly(c,new float[]{3,6,10,6,12,8,21,8,21,19,3,19,3,6}); break;
            case BATTERY: orect(c,2,7,18,10,2); rect(c,21,10,2,4,1); rect(c,5,10,8,4,1); break;
            case BLUETOOTH: poly(c,new float[]{12,2,17,7,12,12,17,17,12,22,12,2}); poly(c,new float[]{12,12,7,7,12,2}); poly(c,new float[]{12,12,7,17,12,22}); break;
            case CALENDAR: orect(c,3,5,18,16,2); line(c,3,9,21,9); line(c,8,3,8,7); line(c,16,3,16,7); rect(c,7,12,3,3,0.5f); rect(c,14,12,3,3,0.5f); break;
            case FOLDER_APP: orect(c,2,5,20,15,2); line(c,2,9,22,9); rect(c,5,12,4,4,1); rect(c,11,12,4,4,1); break;
            case CHEVRON_UP: poly(c,new float[]{5,15,12,8,19,15}); break;
            case CHEVRON_DOWN: poly(c,new float[]{5,9,12,16,19,9}); break;
            case SHIELD: orect(c,5,3,14,18,3); line(c,8,12,11,15); line(c,11,15,16,9); break;
            case FILE: orect(c,5,2,14,20,2); line(c,8,8,16,8); line(c,8,12,16,12); line(c,8,16,13,16); break;
            case TRASH: orect(c,6,6,12,14,2); line(c,4,6,20,6); line(c,9,3,15,3); break;
            case REFRESH: c.drawArc(new RectF(4,4,20,20),40,280,false,stroke); line(c,17,4,20,4); line(c,20,4,20,7); break;
            case APPS: for(int r=0;r<3;r++) for(int co=0;co<3;co++) rect(c,3+co*7,3+r*7,4,4,1); break;
            default: rect(c,3,3,7,7,1); rect(c,14,3,7,7,1); rect(c,3,14,7,7,1); rect(c,14,14,7,7,1);
        }
    }
}
