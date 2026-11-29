package art.photoui.companion;
import android.content.Context;import android.graphics.*;import android.view.View;
/** Preview-only scopes, refreshed at most 5 Hz by the renderer. */
public final class MonitorHistogram extends View {
    private int[] bins;private boolean waveform;private final Paint p=new Paint(3);
    public MonitorHistogram(Context c){super(c);}
    public void data(int[] v,boolean wave){if(v!=bins||wave!=waveform){bins=v;waveform=wave;setContentDescription(wave?"Waveform ความสว่างของภาพพรีวิว":"Histogram ของภาพพรีวิว");invalidate();}}
    @Override protected void onDraw(Canvas c){if(bins==null)return;float d=getResources().getDisplayMetrics().density;p.setColor(0xff9db8b3);p.setTextSize(9*d);c.drawText(waveform?"Waveform · Y":"Histogram · Y",3*d,12*d,p);float bottom=getHeight()-4*d,high=Math.max(1,bottom-20*d);int max=1;for(int n:bins)max=Math.max(max,n);
        if(waveform){p.setStrokeWidth(1);p.setColor(0xff34434b);for(int i=0;i<3;i++){float y=20*d+high*i/2;c.drawLine(0,y,getWidth(),y,p);}for(int y=0;y<64;y++)for(int x=0;x<128;x++){int n=bins[y*128+x];if(n==0)continue;p.setColor(Color.argb(Math.min(255,45+(int)(210*Math.sqrt(n/(double)max))),130,235,193));c.drawRect(x*getWidth()/128f,20*d+y*high/64,(x+1)*getWidth()/128f,20*d+(y+1)*high/64,p);}}
        else{p.setStrokeWidth(Math.max(1,getWidth()/128f));for(int i=0;i<128;i++){float x=i*getWidth()/128f;c.drawLine(x,bottom,x,bottom-bins[i]*high/max,p);}}
    }
}
