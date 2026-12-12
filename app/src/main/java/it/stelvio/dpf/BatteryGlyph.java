package it.stelvio.dpf;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.content.Context;
import android.view.View;

/** One shared battery shape for phone and projected dashboard. */
final class BatteryGlyph extends View {
    private final Paint paint=new Paint(Paint.ANTI_ALIAS_FLAG);
    private double pct=Double.NaN;
    private int color;
    BatteryGlyph(Context context,int initialColor){super(context);color=initialColor;setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);}
    void setLevel(double value,int tint){
        if(Double.compare(pct,value)==0&&color==tint)return;
        pct=value;color=tint;invalidate();
    }
    @Override protected void onDraw(Canvas canvas){super.onDraw(canvas);draw(canvas,paint,getWidth(),getHeight(),pct,color);}
    static Bitmap bitmap(double pct){
        Bitmap b=Bitmap.createBitmap(96,96,Bitmap.Config.ARGB_8888);
        draw(new Canvas(b),new Paint(Paint.ANTI_ALIAS_FLAG),96,96,pct,BatteryLevel.color(pct,false));return b;
    }
    private static void draw(Canvas c,Paint p,int width,int height,double pct,int tint){
        float scale=Math.min(width/28f,height/20f);
        if(scale<=0)return;
        int saved=c.save();c.translate((width-28*scale)/2f,(height-20*scale)/2f);c.scale(scale,scale);
        p.setColor(tint);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(1.7f);
        c.drawRoundRect(new RectF(1.5f,3.8f,23.5f,16.2f),2.3f,2.3f,p);
        p.setStyle(Paint.Style.FILL);c.drawRoundRect(new RectF(25f,7.3f,27f,12.7f),.8f,.8f,p);
        float f=BatteryLevel.fraction(pct);
        if(f>0){float left=4f,right=left+17f*f;c.drawRoundRect(new RectF(left,6.3f,right,13.7f),Math.min(1.1f,(right-left)/2f),1.1f,p);}
        c.restoreToCount(saved);
    }
}
