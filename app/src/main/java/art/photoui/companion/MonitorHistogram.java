package art.photoui.companion;
import android.content.Context;import android.graphics.*;import android.view.View;
public final class MonitorHistogram extends View {
    private int[] bins;private final Paint p=new Paint(3);
    public MonitorHistogram(Context c){super(c);setContentDescription("Histogram ของภาพพรีวิว");}
    public void data(int[] v){if(v!=bins){bins=v;invalidate();}}
    @Override protected void onDraw(Canvas c){if(bins==null)return;float d=getResources().getDisplayMetrics().density;p.setColor(0xff9db8b3);p.setTextSize(8*d);c.drawText("Histogram",4*d,11*d,p);int max=1;for(int n:bins)max=Math.max(max,n);float bottom=getHeight()-4*d,high=Math.max(1,bottom-18*d);p.setStrokeWidth(Math.max(1,getWidth()/128f));for(int i=0;i<128;i++){float x=i*getWidth()/128f;c.drawLine(x,bottom,x,bottom-bins[i]*high/max,p);}}
}
