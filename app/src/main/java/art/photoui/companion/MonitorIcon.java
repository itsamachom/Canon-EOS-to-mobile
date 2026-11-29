package art.photoui.companion;
import android.content.Context;import android.graphics.*;import android.view.View;
/** Scalable vector-drawn controls, with labels, touch targets and accessibility names. */
public final class MonitorIcon extends View {
    public static final int POWER=0,SETTINGS=1,PEAKING=2,HISTOGRAM=3,GRID=4,ZEBRA=5,ZOOM=6,FRAME=7;
    private int accent=0xff79dec7,base=0xff142b2b,opacity=65;
    public void appearance(int a,int b,int o){accent=a;base=b;opacity=o;invalidate();}
    @Override protected void drawableStateChanged(){super.drawableStateChanged();invalidate();}
    private final int kind;private String label;private final Paint p=new Paint(3);
    public MonitorIcon(Context c,int k,String text,OnClickListener click){super(c);kind=k;label=text;setContentDescription(text);setClickable(true);setFocusable(true);setOnClickListener(click);setOnLongClickListener(new OnLongClickListener(){public boolean onLongClick(View v){android.widget.Toast.makeText(getContext(),label,android.widget.Toast.LENGTH_SHORT).show();return true;}});}
    public void label(String text){if(!text.equals(label)){label=text;setContentDescription(text);invalidate();}}
    @Override public void setActivated(boolean active){super.setActivated(active);invalidate();}
    @Override protected void onDraw(Canvas c){super.onDraw(c);float density=getResources().getDisplayMetrics().density,cx=getWidth()/2f,cy=getHeight()/2f-5*density,s=Math.min(10*density,Math.min(getWidth()/4f,getHeight()/4f));p.setStyle(Paint.Style.FILL);p.setColor(MonitorStyle.alpha(isActivated()?accent:base,isActivated()?Math.min(45,opacity):opacity));c.drawRoundRect(2*density,2*density,getWidth()-2*density,getHeight()-2*density,10*density,10*density,p);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(density);p.setColor(MonitorStyle.alpha(accent,isActivated()?80:isPressed()||isFocused()?65:25));c.drawRoundRect(2*density,2*density,getWidth()-2*density,getHeight()-2*density,10*density,10*density,p);p.setColor(isActivated()?accent:0xffdae7ef);p.setAlpha(isEnabled()?255:80);p.setStrokeWidth(1.8f*density);p.setStyle(Paint.Style.STROKE);
        if(kind==POWER){c.drawArc(cx-s,cy-s,cx+s,cy+s,-45,270,false,p);c.drawLine(cx,cy-s*1.3f,cx,cy,p);}
        if(kind==SETTINGS){c.drawCircle(cx,cy,s*.7f,p);c.drawCircle(cx,cy,s*.25f,p);for(int i=0;i<8;i++){double a=i*Math.PI/4;c.drawLine(cx+(float)Math.cos(a)*s*.8f,cy+(float)Math.sin(a)*s*.8f,cx+(float)Math.cos(a)*s*1.12f,cy+(float)Math.sin(a)*s*1.12f,p);}}
        if(kind==PEAKING){for(int i=0;i<4;i++){c.save();c.rotate(i*90,cx,cy);c.drawLine(cx-s,cy-s,cx-s/3,cy-s,p);c.drawLine(cx-s,cy-s,cx-s,cy-s/3,p);c.restore();}c.drawCircle(cx,cy,s*.2f,p);}
        if(kind==HISTOGRAM){c.drawLine(cx-s,cy+s,cx+s,cy+s,p);for(int i=0;i<5;i++){float x=cx-s+i*s/2;c.drawLine(x,cy+s,x,cy+s-new float[]{.5f,1.1f,1.8f,.8f,1.3f}[i]*s,p);}}
        if(kind==FRAME){c.drawRect(cx-s,cy-s*.65f,cx+s,cy+s*.65f,p);c.drawLine(cx-s*.4f,cy+s*.25f,cx+s*.4f,cy-s*.25f,p);c.drawLine(cx+s*.4f,cy-s*.25f,cx+s*.05f,cy-s*.25f,p);}
        if(kind==GRID){c.drawRect(cx-s,cy-s,cx+s,cy+s,p);for(int i=1;i<3;i++){float a=-s+i*2*s/3;c.drawLine(cx+a,cy-s,cx+a,cy+s,p);c.drawLine(cx-s,cy+a,cx+s,cy+a,p);}}
        if(kind==ZEBRA){c.save();c.clipRect(cx-s,cy-s,cx+s,cy+s);for(int i=-3;i<4;i++)c.drawLine(cx-s+i*s,cy+s,cx+s+i*s,cy-s,p);c.restore();c.drawRect(cx-s,cy-s,cx+s,cy+s,p);}
        if(kind==ZOOM){c.drawCircle(cx-2*density,cy-2*density,s*.65f,p);c.drawLine(cx+s*.35f,cy+s*.35f,cx+s,cy+s,p);c.drawLine(cx-s*.45f,cy-2*density,cx+s*.15f,cy-2*density,p);c.drawLine(cx-2*density,cy-s*.45f,cx-2*density,cy+s*.15f,p);}
        p.setStyle(Paint.Style.FILL);p.setTextAlign(Paint.Align.CENTER);p.setTextSize(8*density);float textWidth=p.measureText(label);if(textWidth>getWidth()-8*density)p.setTextSize(Math.max(6*density,8*density*(getWidth()-8*density)/textWidth));c.drawText(label,cx,cy+s+12*density,p);
    }
}
