package art.photoui.companion;
import android.graphics.*;
/** Renderer-owned cached scope: updated on new <=5Hz analysis, composited with the same video frame/layout. */
public final class MonitorHistogram {
    private int[] bins;private boolean waveform;private Bitmap cache;private Canvas canvas;private final Paint p=new Paint(3),copy=new Paint(3);
    private volatile int base=0xff142b2b,accent=0xff79dec7,opacity=65,revision;private int paintedRevision=-1;
    public void appearance(int background,int color,int alpha){base=background;accent=color;opacity=alpha;revision++;}
    public void draw(Canvas target,int[] values,boolean wave,int[] box,float d){
        if(values==null||values.length!=(wave?8192:128)||box==null)return;int w=box[2]-box[0],h=box[3]-box[1];boolean resized=cache==null||cache.getWidth()!=w||cache.getHeight()!=h;
        if(resized){close();cache=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);canvas=new Canvas(cache);}
        if(resized||values!=bins||wave!=waveform||paintedRevision!=revision){
            bins=values;waveform=wave;canvas.drawColor(Color.TRANSPARENT,PorterDuff.Mode.CLEAR);p.setStyle(Paint.Style.FILL);p.setColor((base&0xffffff)|(Math.max(0,Math.min(100,opacity))*255/100<<24));canvas.drawRoundRect(0,0,w,h,12*d,12*d,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(d);p.setColor((accent&0xffffff)|(89<<24));canvas.drawRoundRect(d/2,d/2,w-d/2,h-d/2,12*d,12*d,p);p.setStyle(Paint.Style.FILL);
            p.setColor(0xffd6e6e1);p.setTextSize(9*d);String name=wave?(w<85*d?"Wave · Y":"Waveform · Y"):(w<85*d?"Histo · Y":"Histogram · Y");if(p.measureText(name)>w-6*d)p.setTextSize(7*d);canvas.drawText(name,3*d,12*d,p);
            float bottom=h-4*d,high=Math.max(1,bottom-20*d);int max=1;for(int n:bins)max=Math.max(max,n);p.setColor(accent);
            if(wave){p.setStrokeWidth(1);p.setColor(0xff34434b);for(int i=0;i<3;i++){float y=20*d+high*i/2;canvas.drawLine(0,y,w,y,p);}for(int y=0;y<64;y++)for(int x=0;x<128;x++){int n=bins[y*128+x];if(n==0)continue;p.setColor((accent&0xffffff)|(Math.min(255,45+(int)(210*Math.sqrt(n/(double)max)))<<24));canvas.drawRect(x*w/128f,20*d+y*high/64,(x+1)*w/128f,20*d+(y+1)*high/64,p);}}
            else{p.setStrokeWidth(Math.max(1,w/128f));for(int i=0;i<128;i++){float x=i*w/128f;canvas.drawLine(x,bottom,x,bottom-bins[i]*high/max,p);}}
            paintedRevision=revision;
        }
        target.drawBitmap(cache,box[0],box[1],copy);
    }
    public void close(){if(cache!=null){cache.recycle();cache=null;canvas=null;}}
}
