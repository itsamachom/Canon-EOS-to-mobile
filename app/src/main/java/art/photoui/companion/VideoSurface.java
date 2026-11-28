package art.photoui.companion;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** One native decode and Surface draw, independent of USB and the Activity UI thread. */
public final class VideoSurface extends SurfaceView implements SurfaceHolder.Callback {
    public interface Listener {void presented(long usbMs,long decodeMs,long drawMs,long ageMs);void failed(String text);void dimensions(int width,int height);}
    private final FrameSlot slot=new FrameSlot();
    private final ExecutorService renderer=Executors.newSingleThreadExecutor();
    private final AtomicBoolean queued=new AtomicBoolean();
    private final Listener listener; private volatile boolean ready,closed,accepting;
    private long epoch;private int[] videoRgb; private Bitmap bitmap;private final BitmapFactory.Options options=new BitmapFactory.Options();
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG),lines=new Paint();
    private final RectF destination=new RectF();
    private volatile int[] histogramSnapshot;
    private volatile int hdmiAspect,hdmiRevision;private volatile boolean guardBars;private int signalRevision=-1,lastWidth,lastHeight;private boolean signalAnnounced;private final HdmiSignalGuard signalGuard=new HdmiSignalGuard();private int[] signalRows;
    private volatile boolean peaking,histogram;private volatile int peakSize=2,peakDensity=10,grid;private final Paint peakPaint=new Paint();
    private final FocusPeaking detector=new FocusPeaking();private boolean lastRaw;private volatile boolean filterStrongEdges=true;
    private int[] pixels,luma;private final int[] bins=new int[128];private final Rect sampleRect=new Rect();
    private Bitmap sample,mask;private Canvas sampleCanvas;private int[] marks;
    private long analysisAt=-1;private boolean analysisValid;private volatile int overlayRevision;private int analyzedRevision=-1;
    public VideoSurface(Context context,Listener callback){
        super(context);listener=callback;getHolder().addCallback(this);getHolder().setFormat(PixelFormat.OPAQUE);
        options.inMutable=true;options.inPreferredConfig=Bitmap.Config.RGB_565;
        lines.setStrokeWidth(1);lines.setColor(Color.rgb(255,85,55));
    }
    public void hdmiOptions(int aspect,boolean guard){hdmiAspect=HdmiAspect.choice(aspect);guardBars=guard;hdmiRevision++;}
    public int[] histogramData(){return histogramSnapshot;}
    public void overlays(boolean peak,boolean hist){peaking=peak;histogram=hist;overlayRevision++;}
    public void filterStrongEdges(boolean value){filterStrongEdges=value;overlayRevision++;}
    public void displayOptions(int size,int density,int gridMode){peakSize=Math.max(1,Math.min(3,size));peakDensity=Math.max(5,Math.min(30,density));grid=Math.max(0,Math.min(2,gridMode));overlayRevision++;}
    public synchronized void offer(byte[] jpeg,long at,long usbMs){
        if(!ready||closed)return;if(!accepting){epoch=slot.begin();accepting=true;}
        slot.offer(jpeg,at,usbMs,epoch);schedule();
    }
    public synchronized void offerUvc(byte[] data,int encoding,int w,int h,long at){
        if(!ready||closed)return;if(!accepting){epoch=slot.begin();accepting=true;}slot.offerUvc(data,at,0,epoch,encoding,w,h);schedule();
    }
    public synchronized void clear(){overlayRevision++;histogramSnapshot=null;accepting=false;slot.clear();if(!closed)renderer.execute(new Runnable(){public void run(){analysisValid=false;lastWidth=lastHeight=0;signalGuard.reset();signalAnnounced=false;if(!accepting)blank();}});}
    private void schedule(){if(!closed&&queued.compareAndSet(false,true))try{renderer.execute(drain);}catch(RejectedExecutionException ignored){queued.set(false);}}
    private final Runnable drain=new Runnable(){public void run(){
        try{FrameSlot.Frame f;while(!closed&&(f=slot.take())!=null){
            if(!ready||!slot.current(f.epoch))continue;
            long started=SystemClock.elapsedRealtime();
            try{
                // JPEG dimensions are checked before Android allocates a bitmap.
                byte[] encoded=f.width>0&&f.encoding==0?Mjpeg.complete(f.jpeg):f.jpeg;
                int[] size=f.width>0?UvcFrameFormat.dimensions(encoded,f.encoding,f.width,f.height):PreviewCodec.dimensions(encoded);if(size[0]>4096||size[1]>4096)throw new IllegalArgumentException("เฟรมใหญ่เกินขอบเขตมอนิเตอร์");
                Bitmap decoded;
                if(f.encoding==1){
                    if(videoRgb==null||videoRgb.length<f.width*f.height)videoRgb=new int[f.width*f.height];Yuy2.decode(f.jpeg,f.width,f.height,videoRgb);
                    decoded=bitmap!=null&&bitmap.isMutable()&&bitmap.getWidth()==f.width&&bitmap.getHeight()==f.height&&bitmap.getConfig()==Bitmap.Config.ARGB_8888?bitmap:Bitmap.createBitmap(f.width,f.height,Bitmap.Config.ARGB_8888);decoded.setPixels(videoRgb,0,f.width,0,0,f.width,f.height);
                }else if(PreviewCodec.signedUyvy(f.jpeg)){
                    if(videoRgb==null||videoRgb.length<720*480)videoRgb=new int[720*480];PreviewCodec.decode(f.jpeg,videoRgb);
                    decoded=bitmap!=null&&bitmap.isMutable()&&bitmap.getWidth()==720&&bitmap.getHeight()==480&&bitmap.getConfig()==Bitmap.Config.ARGB_8888?bitmap:Bitmap.createBitmap(720,480,Bitmap.Config.ARGB_8888);
                    decoded.setPixels(videoRgb,0,720,0,0,720,480);
                }else{
                    options.inBitmap=bitmap;
                    try{decoded=BitmapFactory.decodeByteArray(encoded,0,encoded.length,options);}
                    catch(IllegalArgumentException reuse){options.inBitmap=null;decoded=BitmapFactory.decodeByteArray(encoded,0,encoded.length,options);}
                    if(decoded==null)throw new IllegalArgumentException("อ่าน JPEG ไม่สำเร็จ");
                }
                if(bitmap!=null&&decoded!=bitmap)bitmap.recycle();bitmap=decoded;
                long decodedAt=SystemClock.elapsedRealtime();
                if(signalRevision!=hdmiRevision){signalRevision=hdmiRevision;signalGuard.reset();signalAnnounced=false;}
                if(f.width>0&&guardBars){int sw=bitmap.getWidth(),sh=bitmap.getHeight();if(signalRows==null||signalRows.length<sw*3)signalRows=new int[sw*3];for(int row=0;row<3;row++)bitmap.getPixels(signalRows,row*sw,sw,0,sh*(row*3+2)/10,sw,1);
                    if(!signalGuard.present(HdmiSignalGuard.bars(signalRows,sw))){analysisValid=false;histogramSnapshot=null;if(!signalAnnounced&&slot.current(f.epoch)){blank();listener.failed("พบลายแถบสีในภาพ Capture\nพักการแสดงภาพ · ตรวจสัญญาณ HDMI");signalAnnounced=true;}continue;}signalAnnounced=false;
                }
                if(f.width>0&&slot.current(f.epoch)&&(lastWidth!=size[0]||lastHeight!=size[1])){lastWidth=size[0];lastHeight=size[1];listener.dimensions(size[0],size[1]);}
                if(!ready||!slot.current(f.epoch))continue;
                if(peaking||histogram)analyze(bitmap,decodedAt,f.jpeg);else analysisValid=false;
                if(!ready||!slot.current(f.epoch))continue;
                Canvas c=null;try{
                    c=getHolder().lockHardwareCanvas();if(c==null)continue;
                    // Check again after waiting for the display's surface buffer.
                    if(!ready||!slot.current(f.epoch)){c.drawColor(Color.BLACK);continue;}
                    c.drawColor(Color.BLACK);int displayW=f.width>0?HdmiAspect.width(hdmiAspect,bitmap.getWidth()):bitmap.getWidth(),displayH=f.width>0?HdmiAspect.height(hdmiAspect,bitmap.getHeight()):bitmap.getHeight();float scale=Math.min(c.getWidth()/(float)displayW,c.getHeight()/(float)displayH);
                    float w=displayW*scale,h=displayH*scale;destination.set((c.getWidth()-w)/2,(c.getHeight()-h)/2,(c.getWidth()+w)/2,(c.getHeight()+h)/2);
                    c.drawBitmap(bitmap,null,destination,paint);
                    if(analysisValid&&peaking)c.drawBitmap(mask,null,destination,peakPaint);
                    if(grid>0){lines.setColor(0x90ffffff);lines.setStrokeWidth(getResources().getDisplayMetrics().density);int divisions=grid==1?3:4;for(int k=1;k<divisions;k++){float x=destination.left+destination.width()*k/divisions,y=destination.top+destination.height()*k/divisions;c.drawLine(x,destination.top,x,destination.bottom,lines);c.drawLine(destination.left,y,destination.right,y,lines);}}

                }finally{if(c!=null)getHolder().unlockCanvasAndPost(c);}
                long done=SystemClock.elapsedRealtime();
                if(slot.current(f.epoch))listener.presented(f.usbMs,decodedAt-started,done-decodedAt,done-f.receivedAt);
            }catch(Exception e){if(ready&&slot.current(f.epoch)){if(f.width>0){analysisValid=false;histogramSnapshot=null;blank();}listener.failed("แสดงภาพไม่สำเร็จ · "+e.getMessage());}}
        }}finally{queued.set(false);if(!closed&&slot.hasFrame())schedule();}
    }};
    private void analyze(Bitmap source,long now,byte[] data)throws java.io.IOException{
        // Histogram alone is <=5 Hz; enabled peaking follows each decoded frame. USB remains independent.
        if(!peaking&&analysisValid&&analyzedRevision==overlayRevision&&analysisAt>=0&&now-analysisAt<200)return;
        if(pixels==null){pixels=new int[720*480];luma=new int[720*480];marks=new int[720*480];}
        float ratio=Math.min(720f/source.getWidth(),480f/source.getHeight());int w=Math.max(1,Math.round(source.getWidth()*ratio)),h=Math.max(1,Math.round(source.getHeight()*ratio));
        if(sample==null||sample.getWidth()!=w||sample.getHeight()!=h){
            if(sample!=null)sample.recycle();if(mask!=null)mask.recycle();sample=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);mask=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);sampleCanvas=new Canvas(sample);
        }
        boolean raw=PreviewCodec.signedUyvy(data);if(raw!=lastRaw||analyzedRevision!=overlayRevision){detector.reset();lastRaw=raw;}
        if(raw)MonitorAnalysis.fromCameraLuma(data,peaking,luma,bins,marks,peakDensity,detector,filterStrongEdges);
        else{sampleRect.set(0,0,w,h);sampleCanvas.drawBitmap(source,null,sampleRect,paint);sample.getPixels(pixels,0,w,0,0,w,h);MonitorAnalysis.compute(pixels,w,h,peaking,luma,bins,marks,peakDensity,detector,filterStrongEdges);}
        if(peaking){int radius=peakSize-1;if(radius>0){java.util.Arrays.fill(pixels,0,w*h,0);for(int y=0;y<h-peakSize+1;y++)for(int x=0;x<w-peakSize+1;x++){int pos=y*w+x;if(marks[pos]!=0)for(int dy=0;dy<peakSize;dy++)for(int dx=0;dx<peakSize;dx++)pixels[pos+dy*w+dx]=0xe6ff5030;}mask.setPixels(pixels,0,w,0,0,w,h);}else mask.setPixels(marks,0,w,0,0,w,h);}
        if(histogram)histogramSnapshot=bins.clone();
        analysisAt=now;analyzedRevision=overlayRevision;analysisValid=true;
    }
    private void blank(){if(!ready)return;Canvas c=null;try{c=getHolder().lockHardwareCanvas();if(c!=null)c.drawColor(Color.BLACK);}catch(Exception ignored){}finally{if(c!=null)try{getHolder().unlockCanvasAndPost(c);}catch(Exception ignored){}}}
    public void surfaceCreated(SurfaceHolder holder){ready=true;clear();}
    public void surfaceChanged(SurfaceHolder holder,int format,int width,int height){}
    public void surfaceDestroyed(SurfaceHolder holder){ready=false;clear();}
    public synchronized void close(){if(closed)return;closed=true;accepting=false;slot.clear();renderer.execute(new Runnable(){public void run(){if(bitmap!=null)bitmap.recycle();if(sample!=null)sample.recycle();if(mask!=null)mask.recycle();}});renderer.shutdown();}
}
