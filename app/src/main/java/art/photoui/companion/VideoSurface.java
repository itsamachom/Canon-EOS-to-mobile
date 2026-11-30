package art.photoui.companion;
import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicBoolean;

/** One native decode and Surface draw, independent of USB and the Activity UI thread. */
public final class VideoSurface extends SurfaceView implements SurfaceHolder.Callback {
    public interface Listener {void presented(long source,long decodeMs,long drawMs,long ageMs);void failed(long source,String text);void dimensions(long source,int width,int height);void automatic(long source,int profile);void learned(long source,int profile);}
    public final AutoAspect aspectDetector=new AutoAspect();
    private volatile boolean autoAspect,insetEnabled=true,insetDrawn;private volatile int autoProfile,insetZoom=2;
    private Bitmap edgeSample;private Canvas edgeCanvas;private final int[] edgePixels=new int[4096];private long autoAt=-1;
    private final Paint insetPaint=new Paint(3);private final Rect insetSource=new Rect();private final RectF insetDestination=new RectF();
    private final MonitorHistogram scopePainter=new MonitorHistogram();
    public void framing(int percent){framePercent=Math.max(100,Math.min(200,percent));}
    public void centerView(){zoomX=zoomY=.5f;}
    private float magnification(){return zoom>1?zoom:framePercent/100f;}
    public void scopeAppearance(int base,int accent,int opacity){scopePainter.appearance(base,accent,opacity);}
    public void autoOptions(boolean enabled,int current){autoAspect=enabled;autoProfile=current;}
    private volatile MonitorLayout viewport;public void viewportLayout(MonitorLayout value){viewport=value;}
    public void insetOptions(boolean enabled,int magnification){insetEnabled=enabled;insetZoom=magnification==4?4:2;}
    private volatile int backdrop=Color.BLACK;public void backdrop(int color){backdrop=color;}
    public boolean insetVisible(){return insetDrawn;}
    private final FrameSlot slot=new FrameSlot();
    private final ExecutorService renderer=Executors.newSingleThreadExecutor();
    private final AtomicBoolean queued=new AtomicBoolean();
    private final Listener listener; private volatile boolean ready,closed,accepting;
    private int[] videoRgb; private Bitmap bitmap;private final BitmapFactory.Options options=new BitmapFactory.Options();
    private final Paint paint=new Paint(Paint.FILTER_BITMAP_FLAG),lines=new Paint();
    private final RectF destination=new RectF();
    private volatile int[] histogramSnapshot,waveSnapshot;
    private volatile boolean zebra,waveform;private volatile int zebraLevel=95,zoom=1,framePercent=100;private volatile float zoomX=.5f,zoomY=.5f;private final Rect sourceRect=new Rect(),overlayRect=new Rect();
    private float touchX,touchY,downX,downY;private boolean tapMoved;private volatile float pictureLeft,pictureTop,pictureWidth=1,pictureHeight=1;
    private final int[] waveCells=new int[PreviewTools.WAVE_W*PreviewTools.WAVE_H];private long scopeAt=-1;
    private volatile int hdmiAspect,hdmiRevision,stretch=100;private volatile boolean guardBars;private int signalRevision=-1,lastWidth,lastHeight;private boolean signalAnnounced;private final HdmiSignalGuard signalGuard=new HdmiSignalGuard();private int[] signalRows;
    private volatile boolean peaking,histogram;private volatile int peakSize=1,peakDensity=10,grid;private final Paint peakPaint=new Paint();
    private volatile int peakLeft=20,peakTop=16,peakRight=18,peakBottom=22;
    public void peakingArea(int left,int top,int right,int bottom){peakLeft=PeakingArea.clamp(left);peakTop=PeakingArea.clamp(top);peakRight=PeakingArea.clamp(right);peakBottom=PeakingArea.clamp(bottom);overlayRevision++;}
    private final FocusPeaking detector=new FocusPeaking();private volatile boolean filterStrongEdges=true;
    private int[] pixels,luma;private final int[] bins=new int[128];private final Rect sampleRect=new Rect();
    private Bitmap sample,mask;private Canvas sampleCanvas;private int[] marks;
    private long analysisAt=-1;private boolean analysisValid;private volatile int overlayRevision;private int analyzedRevision=-1;
    public VideoSurface(Context context,Listener callback){
        super(context);listener=callback;getHolder().addCallback(this);getHolder().setFormat(PixelFormat.OPAQUE);
        options.inMutable=true;options.inPreferredConfig=Bitmap.Config.RGB_565;
        lines.setStrokeWidth(1);lines.setColor(Color.rgb(255,85,55));
    }
    public void hdmiOptions(int aspect,boolean guard,int height){hdmiAspect=HdmiAspect.choice(aspect);if(guardBars!=guard)hdmiRevision++;guardBars=guard;stretch=Math.max(75,Math.min(150,height));}
    public int[] histogramData(){return histogramSnapshot;}
    public int[] waveformData(){return waveSnapshot;}
    public void tools(boolean stripes,int level,boolean wave,int magnification){zebra=stripes;zebraLevel=level;waveform=wave;zoom=magnification==2||magnification==4?magnification:1;overlayRevision++;}
    @Override public boolean onTouchEvent(MotionEvent event){
        float factor=magnification();if(factor==1){int action=event.getActionMasked();if(action==MotionEvent.ACTION_DOWN){downX=event.getX();downY=event.getY();tapMoved=false;if(insetEnabled&&insetDrawn)selectFocus(event);return true;}if(action==MotionEvent.ACTION_MOVE){float limit=ViewConfiguration.get(getContext()).getScaledTouchSlop();if(Math.abs(event.getX()-downX)>limit||Math.abs(event.getY()-downY)>limit)tapMoved=true;if(insetEnabled&&insetDrawn)selectFocus(event);return true;}if(action==MotionEvent.ACTION_UP){if(insetEnabled&&insetDrawn)selectFocus(event);else if(!tapMoved)performClick();return true;}return true;}float x=(event.getX()-pictureLeft)/Math.max(1,pictureWidth),y=(event.getY()-pictureTop)/Math.max(1,pictureHeight);
        if(event.getActionMasked()==MotionEvent.ACTION_DOWN){if(x<0||x>1||y<0||y>1)return false;if(zoom>1){float[] r=PreviewTools.region(factor,zoomX,zoomY);zoomX=r[0]+Math.max(0,Math.min(1,x))/factor;zoomY=r[1]+Math.max(0,Math.min(1,y))/factor;}touchX=x;touchY=y;return true;}
        if(event.getActionMasked()==MotionEvent.ACTION_MOVE){float[] r=PreviewTools.region(factor,zoomX,zoomY);zoomX=(r[0]+r[2])/2-(x-touchX)/factor;zoomY=(r[1]+r[3])/2-(y-touchY)/factor;touchX=x;touchY=y;return true;}return true;
    }
    private void selectFocus(MotionEvent event){if(event.getX()<pictureLeft||event.getX()>pictureLeft+pictureWidth||event.getY()<pictureTop||event.getY()>pictureTop+pictureHeight)return;zoomX=Math.max(0,Math.min(1,(event.getX()-pictureLeft)/Math.max(1,pictureWidth)));zoomY=Math.max(0,Math.min(1,(event.getY()-pictureTop)/Math.max(1,pictureHeight)));}
    @Override public boolean performClick(){super.performClick();return true;}
    public void overlays(boolean peak,boolean hist){peaking=peak;histogram=hist;overlayRevision++;}
    public void filterStrongEdges(boolean value){filterStrongEdges=value;overlayRevision++;}
    public void displayOptions(int size,int density,int gridMode){peakSize=Math.max(1,Math.min(3,size));peakDensity=Math.max(5,Math.min(30,density));grid=Math.max(0,Math.min(2,gridMode));overlayRevision++;}
    public synchronized long startSource(){accepting=false;long token=slot.startSource();resetDisplay();return token;}
    public synchronized void stopSource(){slot.stopSource();resetDisplay();}
    public synchronized void offerUvc(byte[] data,int encoding,int w,int h,long at,long token){
        if(!ready||closed)return;if(slot.offer(data,at,token,encoding,w,h)){accepting=true;schedule();}
    }
    public synchronized void clear(){slot.clearFrames();resetDisplay();}
    private void resetDisplay(){overlayRevision++;histogramSnapshot=null;waveSnapshot=null;zoomX=zoomY=.5f;accepting=false;if(!closed)try{renderer.execute(new Runnable(){public void run(){analysisValid=false;insetDrawn=false;autoAt=-1;aspectDetector.resetFlow();lastWidth=lastHeight=0;signalGuard.reset();signalAnnounced=false;if(!accepting)blank();}});}catch(RejectedExecutionException ignored){}}
    private void schedule(){if(!closed&&queued.compareAndSet(false,true))try{renderer.execute(drain);}catch(RejectedExecutionException ignored){queued.set(false);}}
    private final Runnable drain=new Runnable(){public void run(){
        try{FrameSlot.Frame f;while(!closed&&(f=slot.take())!=null){
            if(!ready||!slot.current(f.epoch))continue;
            long started=SystemClock.elapsedRealtime();
            try{
                // JPEG dimensions are checked before Android allocates a bitmap.
                byte[] encoded=f.encoding==0?Mjpeg.complete(f.data):f.data;
                int[] size=UvcFrameFormat.dimensions(encoded,f.encoding,f.width,f.height);
                Bitmap decoded;
                if(f.encoding==1){
                    if(videoRgb==null||videoRgb.length<f.width*f.height)videoRgb=new int[f.width*f.height];Yuy2.decode(f.data,f.width,f.height,videoRgb);
                    decoded=bitmap!=null&&bitmap.isMutable()&&bitmap.getWidth()==f.width&&bitmap.getHeight()==f.height&&bitmap.getConfig()==Bitmap.Config.ARGB_8888?bitmap:Bitmap.createBitmap(f.width,f.height,Bitmap.Config.ARGB_8888);decoded.setPixels(videoRgb,0,f.width,0,0,f.width,f.height);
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
                    if(!signalGuard.present(HdmiSignalGuard.bars(signalRows,sw))){analysisValid=false;histogramSnapshot=null;waveSnapshot=null;if(!signalAnnounced&&slot.current(f.epoch)){blank();listener.failed(f.source,"พบลายแถบสีในภาพ Capture\nพักการแสดงภาพ · ตรวจสัญญาณ HDMI");signalAnnounced=true;}continue;}signalAnnounced=false;
                }
                if(f.width>0&&slot.current(f.epoch)&&(lastWidth!=size[0]||lastHeight!=size[1])){lastWidth=size[0];lastHeight=size[1];listener.dimensions(f.source,size[0],size[1]);}
                if(!ready||!slot.current(f.epoch))continue;
                if((autoAspect||aspectDetector.learning())&&(autoAt<0||decodedAt-autoAt>=200)){
                    autoAt=decodedAt;if(edgeSample==null){edgeSample=Bitmap.createBitmap(64,64,Bitmap.Config.ARGB_8888);edgeCanvas=new Canvas(edgeSample);}edgeCanvas.drawBitmap(bitmap,null,new Rect(0,0,64,64),paint);edgeSample.getPixels(edgePixels,0,64,0,0,64,64);
                    int detected=aspectDetector.accept(AutoAspect.signature(edgePixels),bitmap.getWidth(),bitmap.getHeight(),decodedAt,autoProfile,autoAspect);
                    if(slot.current(f.epoch)){if(detected>=10)listener.learned(f.source,detected-10);else if(detected>=0)listener.automatic(f.source,detected);}
                }
                if(peaking||histogram||zebra||waveform)analyze(bitmap,decodedAt);else analysisValid=false;
                if(!ready||!slot.current(f.epoch))continue;
                Canvas c=null;try{
                    c=getHolder().lockHardwareCanvas();if(c==null)continue;
                    // Check again after waiting for the display's surface buffer.
                    if(!ready||!slot.current(f.epoch)){c.drawColor(Color.BLACK);continue;}
                    c.drawColor(backdrop);int displayW=f.width>0?HdmiAspect.width(hdmiAspect,bitmap.getWidth())*100:bitmap.getWidth()*100,displayH=f.width>0?HdmiAspect.height(hdmiAspect,bitmap.getHeight())*stretch:bitmap.getHeight()*100;MonitorLayout plan=viewport;if(plan==null)plan=new MonitorLayout(c.getWidth(),c.getHeight(),displayW,displayH,getResources().getDisplayMetrics().density,insetEnabled,histogram||waveform);
                    destination.set(plan.video[0],plan.video[1],plan.video[2],plan.video[3]);
                    float factor=magnification();float[] region=PreviewTools.region(factor,zoomX,zoomY);
                    sourceRect.set(Math.round(region[0]*bitmap.getWidth()),Math.round(region[1]*bitmap.getHeight()),Math.round(region[2]*bitmap.getWidth()),Math.round(region[3]*bitmap.getHeight()));
                    pictureLeft=destination.left;pictureTop=destination.top;pictureWidth=destination.width();pictureHeight=destination.height();c.drawBitmap(bitmap,sourceRect,destination,paint);
                    if(analysisValid&&(peaking||zebra)){overlayRect.set(Math.round(region[0]*mask.getWidth()),Math.round(region[1]*mask.getHeight()),Math.round(region[2]*mask.getWidth()),Math.round(region[3]*mask.getHeight()));c.drawBitmap(mask,overlayRect,destination,peakPaint);}
                    if(factor>1){lines.setStyle(Paint.Style.FILL);lines.setColor(0xfffbd56a);lines.setTextSize(16*getResources().getDisplayMetrics().scaledDensity);c.drawText((zoom>1?"โฟกัส "+zoom+"×":"ขยาย "+framePercent+"%")+" · ตัดขอบภาพ",destination.left+8,destination.top+24*getResources().getDisplayMetrics().density,lines);}

                    if(histogram||waveform)scopePainter.draw(c,waveform?waveSnapshot:histogramSnapshot,waveform,plan.scope,getResources().getDisplayMetrics().density);
                    drawInset(c,bitmap,plan);
                    if(grid>0){lines.setColor(0x90ffffff);lines.setStrokeWidth(getResources().getDisplayMetrics().density);int divisions=grid==1?3:4;for(int k=1;k<divisions;k++){float x=destination.left+destination.width()*k/divisions,y=destination.top+destination.height()*k/divisions;c.drawLine(x,destination.top,x,destination.bottom,lines);c.drawLine(destination.left,y,destination.right,y,lines);}}

                }finally{if(c!=null)getHolder().unlockCanvasAndPost(c);}
                long done=SystemClock.elapsedRealtime();
                if(slot.current(f.epoch))listener.presented(f.source,decodedAt-started,done-decodedAt,done-f.receivedAt);
            }catch(Exception e){if(ready&&slot.current(f.epoch)){if(f.width>0){analysisValid=false;histogramSnapshot=null;blank();}listener.failed(f.source,"แสดงภาพไม่สำเร็จ · "+e.getMessage());}}
        }}finally{queued.set(false);if(!closed&&slot.hasFrame())schedule();}
    }};
    private void drawInset(Canvas c,Bitmap source,MonitorLayout plan){
        insetDrawn=false;if(!insetEnabled||magnification()!=1)return;float d=getResources().getDisplayMetrics().density;
        int[] box=plan.inset;if(box==null)return;
        insetDestination.set(box[0],box[1],box[2],box[3]);float[] crop=FocusInset.crop(zoomX,zoomY,insetDestination.width(),destination.width(),destination.height(),insetZoom);
        insetSource.set(Math.max(0,(int)(crop[0]*source.getWidth())),Math.max(0,(int)(crop[1]*source.getHeight())),Math.min(source.getWidth(),Math.max(1,(int)Math.ceil(crop[2]*source.getWidth()))),Math.min(source.getHeight(),Math.max(1,(int)Math.ceil(crop[3]*source.getHeight()))));
        c.drawBitmap(source,insetSource,insetDestination,paint);insetPaint.setColor(0xfff5ce77);insetPaint.setStyle(Paint.Style.STROKE);insetPaint.setStrokeWidth(d);c.drawRect(insetDestination,insetPaint);
        c.drawRect(destination.left+crop[0]*destination.width(),destination.top+crop[1]*destination.height(),destination.left+crop[2]*destination.width(),destination.top+crop[3]*destination.height(),insetPaint);
        c.save();c.clipRect(insetDestination);insetPaint.setStyle(Paint.Style.FILL);insetPaint.setColor(0xc0000000);c.drawRect(box[0],box[3]-16*d,box[2],box[3],insetPaint);insetPaint.setColor(Color.WHITE);insetPaint.setTextSize(10*d);c.drawText("Focus "+insetZoom+"×",box[0]+3*d,box[3]-4*d,insetPaint);c.restore();insetDrawn=true;
    }
    private void analyze(Bitmap source,long now){
        // Histogram alone is <=5 Hz; enabled peaking follows each decoded frame. USB remains independent.
        if(!peaking&&!zebra&&analysisValid&&analyzedRevision==overlayRevision&&analysisAt>=0&&now-analysisAt<200)return;
        if(pixels==null){pixels=new int[720*480];luma=new int[720*480];marks=new int[720*480];}
        float ratio=Math.min(720f/source.getWidth(),480f/source.getHeight());int w=Math.max(1,Math.round(source.getWidth()*ratio)),h=Math.max(1,Math.round(source.getHeight()*ratio));
        if(sample==null||sample.getWidth()!=w||sample.getHeight()!=h){
            if(sample!=null)sample.recycle();if(mask!=null)mask.recycle();sample=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);mask=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);sampleCanvas=new Canvas(sample);
        }
        if(analyzedRevision!=overlayRevision)detector.reset();
        sampleRect.set(0,0,w,h);sampleCanvas.drawBitmap(source,null,sampleRect,paint);sample.getPixels(pixels,0,w,0,0,w,h);int[] area=PeakingArea.bounds(w,h,peakLeft,peakTop,peakRight,peakBottom);MonitorAnalysis.compute(pixels,w,h,peaking,luma,bins,marks,peakDensity,detector,filterStrongEdges,area);
        // Reuse the sample buffer for the combined mask; do not allocate per frame.
        if(peaking)PeakingArea.dilate(marks,pixels,w,h,peakSize,area);else java.util.Arrays.fill(pixels,0,w*h,0);
        if(zebra){int limit=PreviewTools.threshold(zebraLevel);for(int y=0;y<h;y++)for(int x=0;x<w;x++){int i=y*w+x;if(pixels[i]==0&&PreviewTools.zebra(luma[i],limit,x,y))pixels[i]=0xc8ffffff;}}
        if(peaking||zebra)mask.setPixels(pixels,0,w,0,0,w,h);
        if(scopeAt<0||now-scopeAt>=200||analyzedRevision!=overlayRevision){if(histogram)histogramSnapshot=bins.clone();if(waveform){PreviewTools.waveform(luma,w,h,waveCells);waveSnapshot=waveCells.clone();}scopeAt=now;}
        analysisAt=now;analyzedRevision=overlayRevision;analysisValid=true;
    }
    private void blank(){insetDrawn=false;if(!ready)return;Canvas c=null;try{c=getHolder().lockHardwareCanvas();if(c!=null)c.drawColor(Color.BLACK);}catch(Exception ignored){}finally{if(c!=null)try{getHolder().unlockCanvasAndPost(c);}catch(Exception ignored){}}}
    public void surfaceCreated(SurfaceHolder holder){ready=true;clear();}
    public void surfaceChanged(SurfaceHolder holder,int format,int width,int height){}
    public void surfaceDestroyed(SurfaceHolder holder){ready=false;clear();}
    public synchronized void close(){if(closed)return;closed=true;accepting=false;slot.stopSource();renderer.execute(new Runnable(){public void run(){if(bitmap!=null)bitmap.recycle();if(sample!=null)sample.recycle();if(mask!=null)mask.recycle();if(edgeSample!=null)edgeSample.recycle();scopePainter.close();}});renderer.shutdown();}
}
