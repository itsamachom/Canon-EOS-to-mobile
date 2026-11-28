package art.photoui.companion;
import android.app.*;
import android.content.*;
import android.graphics.Color;
import android.hardware.usb.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import android.net.Uri;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Native, movie-only USB monitor. No browser, media gallery or camera-control bridge. */
public final class MainActivity extends Activity {
    private static final String PERMISSION="art.photoui.companion.USB_PERMISSION";
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ScheduledExecutorService usbWorker=Executors.newSingleThreadScheduledExecutor();
    private UsbManager usb;private UsbDevice candidate;private volatile Session session;
    private volatile boolean destroyed,paused,connecting,closing;private boolean registered;
    private VideoSurface surface;private TextView message,stats,heading,exposure;private Button connect,peak,hist,probe;
    private RecSample pendingSample;private boolean sampleDialog;
    private boolean peaking,histogram;private volatile String state="ต่อ Canon 600D ด้วย USB OTG · ใช้เฉพาะโหมด Movie";
    private volatile String metrics="12 fps เป้ารับ · ยังไม่มีผลวัดจริง";private volatile long lastPresented;
    private final ArrayDeque<String> diagnostics=new ArrayDeque<String>();
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private synchronized void log(String text){if(diagnostics.size()>=40)diagnostics.removeFirst();diagnostics.addLast(text);}
    private void state(String text){state=text;log(text);}
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);usb=(UsbManager)getSystemService(USB_SERVICE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN);
        FrameLayout root=new FrameLayout(this);root.setBackgroundColor(Color.BLACK);
        surface=new VideoSurface(this,new VideoSurface.Listener(){
            public void presented(long usbMs,long decodeMs,long drawMs,long ageMs){Session s=session;if(s==null||!s.videoEligible||paused)return;
                lastPresented=SystemClock.elapsedRealtime();s.displayed.incrementAndGet();s.lastUsb=usbMs;s.lastDecode=decodeMs;s.lastDraw=drawMs;s.lastAge=ageMs;
            }
            public void failed(String text){Session s=session;if(s!=null){s.videoEligible=false;state(text);}}
        });root.addView(surface,new FrameLayout.LayoutParams(-1,-1));
        message=new TextView(this);message.setTextColor(Color.rgb(218,230,236));message.setTextSize(19);message.setGravity(Gravity.CENTER);message.setPadding(dp(25),dp(50),dp(25),dp(65));
        root.addView(message,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout bar=new LinearLayout(this);bar.setOrientation(LinearLayout.HORIZONTAL);bar.setGravity(Gravity.CENTER_VERTICAL);bar.setPadding(dp(10),0,dp(6),0);bar.setBackgroundColor(0xa0081117);
        heading=new TextView(this);heading.setText("600D VIDEO · 0.5.2");heading.setTextColor(Color.WHITE);heading.setTextSize(12);heading.setGravity(Gravity.CENTER_VERTICAL);bar.addView(heading,new LinearLayout.LayoutParams(0,dp(46),1));
        probe=button("เก็บข้อมูล REC",new View.OnClickListener(){public void onClick(View v){requestSample();}});bar.addView(probe);
        connect=button("เชื่อมต่อ",new View.OnClickListener(){public void onClick(View v){if(session!=null)disconnect(false);else scan();}});bar.addView(connect);
        FrameLayout.LayoutParams top=new FrameLayout.LayoutParams(-1,dp(46),Gravity.TOP);root.addView(bar,top);
        LinearLayout bottom=new LinearLayout(this);bottom.setGravity(Gravity.CENTER_VERTICAL);bottom.setPadding(dp(10),0,dp(6),0);bottom.setBackgroundColor(0xa0081117);
        stats=new TextView(this);stats.setTextColor(Color.rgb(179,205,207));stats.setTextSize(10);stats.setMaxLines(2);stats.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){copyDiagnostics();return true;}});bottom.addView(stats,new LinearLayout.LayoutParams(0,dp(46),1));
        peak=button("Peaking ปิด",new View.OnClickListener(){public void onClick(View v){peaking=!peaking;surface.overlays(peaking,histogram);peak.setText(peaking?"Peaking เปิด":"Peaking ปิด");}});bottom.addView(peak);
        hist=button("Histogram ปิด",new View.OnClickListener(){public void onClick(View v){histogram=!histogram;surface.overlays(peaking,histogram);hist.setText(histogram?"Histogram เปิด":"Histogram ปิด");}});bottom.addView(hist);
        exposure=new TextView(this);exposure.setTextColor(Color.WHITE);exposure.setTextSize(13);exposure.setGravity(Gravity.CENTER);exposure.setBackgroundColor(0xa0081117);
        FrameLayout.LayoutParams hud=new FrameLayout.LayoutParams(-1,dp(30),Gravity.BOTTOM);hud.bottomMargin=dp(46);root.addView(exposure,hud);
        FrameLayout.LayoutParams lower=new FrameLayout.LayoutParams(-1,dp(46),Gravity.BOTTOM);root.addView(bottom,lower);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){public WindowInsets onApplyWindowInsets(View v,WindowInsets i){
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);}
            else v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
        }});setContentView(root);
        IntentFilter f=new IntentFilter(PERMISSION);f.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(receiver,f);registered=true;
        main.post(ui);usbWorker.schedule(tick,200,TimeUnit.MILLISECONDS);
    }
    private Button button(String title,View.OnClickListener click){Button b=new Button(this);b.setText(title);b.setTextSize(11);b.setTextColor(Color.rgb(144,228,205));b.setMinWidth(0);b.setMinimumWidth(0);b.setPadding(dp(10),0,dp(10),0);b.setAllCaps(false);b.setOnClickListener(click);return b;}
    private final Runnable ui=new Runnable(){public void run(){if(destroyed)return;
        Session s=session;long now=SystemClock.elapsedRealtime();boolean playing=s!=null&&s.videoEligible&&!paused&&now-lastPresented<1500&&lastPresented>0;
        if(!playing&&s!=null&&s.videoEligible&&lastPresented>0&&now-lastPresented>=1500){s.videoEligible=false;surface.clear();state("ภาพค้าง · รอ JPEG ใหม่จากกล้อง");}
        message.setVisibility(playing?View.GONE:View.VISIBLE);message.setText(state);
        probe.setEnabled(s!=null&&!connecting&&!sampleDialog);
        heading.setText("600D VIDEO · "+(s==null?"0.5.2":s.recording?"● REC":"Movie monitor"));
        connect.setText(s==null?"เชื่อมต่อ":"ยกเลิก");connect.setEnabled(!connecting&&!closing&&!paused);
        if(s!=null&&now-s.statsAt>=1000){long elapsed=Math.max(1,now-s.statsAt);metrics=String.format(Locale.US,"รับ %.1f / แสดง %.1f fps · USB %d ms\nDecode %d · Draw %d · หลังรับ→ส่งจอ %d ms",s.received.getAndSet(0)*1000.0/elapsed,s.displayed.getAndSet(0)*1000.0/elapsed,s.lastUsb,s.lastDecode,s.lastDraw,s.lastAge);s.statsAt=now;}
        exposure.setVisibility(s!=null&&s.movieMode?View.VISIBLE:View.GONE);exposure.setText(s==null?"":s.exposureText);
        stats.setText(metrics);main.postDelayed(this,500);
    }};
    private final BroadcastReceiver receiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
        if(PERMISSION.equals(i.getAction())){if(candidate!=null&&usb.hasPermission(candidate)){if(!paused)open(candidate);else connecting=false;}else{connecting=false;state("ไม่ได้รับสิทธิ์ USB · กดเชื่อมต่อเพื่อลองใหม่");}}
        else if(UsbManager.ACTION_USB_DEVICE_DETACHED.equals(i.getAction())){UsbDevice d=i.getParcelableExtra(UsbManager.EXTRA_DEVICE);Session s=session;if(candidate!=null&&d!=null&&candidate.getDeviceId()==d.getDeviceId()){candidate=null;connecting=false;}if(s!=null&&d!=null&&s.device.getDeviceId()==d.getDeviceId())disconnect(true);}
    }};
    private void scan(){
        if(destroyed||paused||connecting||closing||session!=null)return;
        candidate=null;for(UsbDevice d:usb.getDeviceList().values())if(d.getVendorId()==0x04a9&&d.getProductId()==0x3218){candidate=d;break;}
        if(candidate==null){state("ยังไม่พบ 600D · ตรวจสาย USB Mini-B / OTG และเปิดกล้อง");return;}
        connecting=true;state("กำลังเชื่อมต่อ Canon 600D…");
        if(usb.hasPermission(candidate))open(candidate);
        else usb.requestPermission(candidate,PendingIntent.getBroadcast(this,0,new Intent(PERMISSION).setPackage(getPackageName()),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
    }
    private void open(final UsbDevice device){if(destroyed||session!=null)return;connecting=true;
        usbWorker.execute(new Runnable(){public void run(){Session s=null;try{
            if(destroyed||paused)return;s=new Session(device);session=s;s.start();if(s!=session||destroyed||paused)return;
            state("เชื่อมต่อแล้ว · รอเฉพาะโหมดวิดีโอ (Movie)");
        }catch(Exception e){if(s!=null){if(session==s)session=null;s.abort();}state("เชื่อมต่อไม่สำเร็จ · "+e.getMessage());}
        finally{if(s!=null&&(paused||destroyed)&&session==s){session=null;try{s.close();}catch(Exception ignored){s.abort();}}connecting=false;}}});
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(destroyed)return;long started=SystemClock.elapsedRealtime(),next=200;Session s=session;
        try{if(s!=null&&!paused&&!connecting&&!s.cancelled){long requested;try{requested=s.monitor.step();}finally{s.deliverSample();}next=MovieMonitor.delay(SystemClock.elapsedRealtime()-started,requested);}}
        catch(Ptp.Rejected e){if(e.code==0x2019||e.code==0xa102){if(s!=null){s.clear("กล้องยังไม่พร้อม · รอเฟรมใหม่");}next=100;}else fail(s,e);}
        catch(Exception e){fail(s,e);}
        finally{if(!destroyed)try{usbWorker.schedule(this,next,TimeUnit.MILLISECONDS);}catch(RejectedExecutionException ignored){}}
    }};
    private void fail(Session s,Exception e){if(s!=null&&s==session){session=null;s.abort();surface.clear();lastPresented=0;metrics="ไม่มีการรับภาพ · กดเชื่อมต่อเพื่อลองใหม่";state("USB หยุดตอบสนอง · "+e.getMessage()+" · กดเชื่อมต่อใหม่");}}
    private void disconnect(boolean detached){final Session s=session;session=null;lastPresented=0;surface.clear();metrics="12 fps เป้ารับ · ยังไม่มีผลวัดจริง";
        state(detached?"ถอดสาย USB แล้ว":"หยุดรับภาพ · เชื่อมต่อเพื่อใช้โหมด Movie");if(s==null)return;
        s.videoEligible=false;if(detached){s.abort();return;}closing=true;
        usbWorker.execute(new Runnable(){public void run(){try{s.close();}catch(Exception e){log("EVF cleanup: "+e.getMessage());}finally{s.abort();closing=false;}}});
    }
    private void requestSample(){
        if(session==null||sampleDialog)return;
        new AlertDialog.Builder(this).setTitle("เก็บตัวอย่างช่วง REC").setMessage("กด REC ที่กล้องให้เกิดหน้าจอดำก่อน แล้วเก็บข้อมูลหนึ่งเฟรม ไฟล์อาจมีภาพที่กล้องเห็น บันทึก ZIP แล้วส่งให้ผู้พัฒนาเพื่อตรวจรูปแบบภาพ").setNegativeButton("ยกเลิก",null).setPositiveButton("เก็บและเลือกที่บันทึก",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){final Session s=session;if(s==null||s.cancelled)return;usbWorker.execute(new Runnable(){public void run(){if(s==session&&!s.cancelled){s.camera.sampleRequested=true;state("รอตัวอย่าง REC ที่ไม่ใช่ JPEG · เมื่อได้แล้วจะเปิดหน้าบันทึก");}}});}}).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);if(request!=51)return;sampleDialog=false;final RecSample saved=pendingSample;pendingSample=null;
        if(result!=RESULT_OK||data==null||data.getData()==null||saved==null)return;final Uri uri=data.getData();
        usbWorker.execute(new Runnable(){public void run(){try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("เปิดไฟล์ไม่ได้");saved.write(out);main.post(new Runnable(){public void run(){if(!destroyed)Toast.makeText(MainActivity.this,"บันทึก ZIP แล้ว · ส่งไฟล์นี้กลับในแชต",Toast.LENGTH_LONG).show();}});}catch(Exception e){log("บันทึกตัวอย่างไม่สำเร็จ: "+e.getMessage());main.post(new Runnable(){public void run(){if(!destroyed)Toast.makeText(MainActivity.this,"บันทึกตัวอย่างไม่สำเร็จ",Toast.LENGTH_LONG).show();}});}}});
    }
    private void copyDiagnostics(){StringBuilder b=new StringBuilder("600D Video Monitor 0.5.2\nAndroid "+Build.VERSION.RELEASE+" / "+Build.MANUFACTURER+" "+Build.MODEL+"\n");b.append(metrics).append('\n');Session s=session;if(s!=null)b.append(s.exposureText).append('\n').append(s.camera==null?"":s.camera.frameSummary).append('\n');synchronized(this){for(String line:diagnostics)b.append(line).append('\n');}
        ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("600D diagnostics",b.toString()));Toast.makeText(this,"คัดลอกสถานะแล้ว",Toast.LENGTH_SHORT).show();}
    private final class Session implements MovieMonitor.Output {
        final UsbDevice device;final UsbDeviceConnection connection;final UsbInterface iface;final Ptp ptp;
        EosCamera camera;MovieMonitor monitor;boolean opened,remote,eventMode;volatile boolean cancelled,videoEligible,recording,movieMode;
        volatile String exposureText="Shutter — · f/— · ISO — · EV —";
        final AtomicInteger received=new AtomicInteger(),displayed=new AtomicInteger();volatile long lastUsb,lastDecode,lastDraw,lastAge;long statsAt=SystemClock.elapsedRealtime();int timeout=3000;
        Session(UsbDevice d)throws IOException{
            device=d;UsbInterface chosen=null;UsbEndpoint input=null,output=null;
            for(int i=0;i<d.getInterfaceCount();i++){UsbInterface f=d.getInterface(i);if(f.getInterfaceClass()!=6)continue;UsbEndpoint in=null,out=null;
                for(int k=0;k<f.getEndpointCount();k++){UsbEndpoint e=f.getEndpoint(k);if(e.getType()==UsbConstants.USB_ENDPOINT_XFER_BULK){if(e.getDirection()==UsbConstants.USB_DIR_IN)in=e;else out=e;}}
                if(in!=null&&out!=null){chosen=f;input=in;output=out;break;}}
            if(chosen==null)throw new IOException("ไม่พบ PTP USB interface");iface=chosen;connection=usb.openDevice(d);
            if(connection==null)throw new IOException("เปิด USB ไม่สำเร็จ");if(!connection.claimInterface(iface,true)){connection.close();throw new IOException("USB ถูกแอปอื่นใช้งาน");}
            final UsbEndpoint in=input,out=output;
            ptp=new Ptp(new Ptp.Wire(){public int read(byte[] b)throws IOException{if(cancelled)throw new IOException("ถอดสายแล้ว");return connection.bulkTransfer(in,b,b.length,timeout);}
                public int write(byte[] b,int off,int n)throws IOException{if(cancelled)throw new IOException("ถอดสายแล้ว");return connection.bulkTransfer(out,b,off,n,timeout);}});
        }
        Ptp.Reply call(int op,int...args)throws IOException{Ptp.Reply r=ptp.call(op,args);r.requireOK();return r;}
        void start()throws IOException{
            Ptp.Device info=Ptp.device(call(0x1001).data);if(!info.is600D())throw new IOException("รองรับเฉพาะ 600D / T3i / Kiss X5");
            call(0x1002,1);opened=true;if(info.operations.contains(0x9114)){call(0x9114,1);remote=true;}if(info.operations.contains(0x9115)){call(0x9115,1);eventMode=true;}
            info=Ptp.device(call(0x1001).data);
            EosCamera.Clock clock=new EosCamera.Clock(){public long now(){return SystemClock.elapsedRealtime();}public void pause(long n)throws IOException{try{Thread.sleep(n);}catch(InterruptedException e){Thread.currentThread().interrupt();throw new IOException(e);}}};
            camera=new EosCamera(new EosCamera.Port(){public Ptp.Reply call(int op,int...args)throws IOException{return ptp.call(op,args);}public Ptp.Reply set(int p,long v)throws IOException{return ptp.setProperty(p,v);}},clock,info.operations);
            if(!camera.canLive())throw new IOException("กล้องไม่ประกาศรองรับ USB Live View");camera.requestLiveProperties();monitor=new MovieMonitor(camera,clock,this);timeout=1000;log(info.model+" firmware "+info.version);
        }
        public void frame(byte[] jpeg,long at,long ms){if(this!=session||paused||cancelled)return;received.incrementAndGet();videoEligible=true;surface.offer(jpeg,at,ms);}
        public void clear(String text){if(this!=session)return;movieMode=camera!=null&&camera.movie();if(movieMode)exposureText=ExposureReadout.summary(camera.properties);videoEligible=false;surface.clear();lastPresented=0;metrics="12 fps เป้ารับ · รอภาพ Movie";state(text);}
        public void status(boolean rec){recording=rec;movieMode=camera.movie();exposureText=ExposureReadout.summary(camera.properties);}
        void deliverSample(){if(camera==null||camera.sample==null)return;final RecSample captured=camera.sample;camera.sample=null;
            main.post(new Runnable(){public void run(){if(destroyed||sampleDialog)return;pendingSample=captured;sampleDialog=true;
                try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip").putExtra(Intent.EXTRA_TITLE,"600D-REC-sample.zip"),51);}catch(Exception e){sampleDialog=false;pendingSample=null;state("เปิดหน้าบันทึกไม่ได้ · "+e.getMessage());}
            }});
        }
        void close()throws IOException{if(cancelled)return;timeout=1000;try{if(monitor!=null)monitor.close();if(eventMode)call(0x9115,0);if(remote)call(0x9114,0);if(opened)call(0x1003);}finally{abort();}}
        void abort(){cancelled=true;videoEligible=false;connection.close();}
    }
    @Override protected void onPause(){paused=true;if(session!=null)disconnect(false);super.onPause();}
    @Override protected void onResume(){super.onResume();paused=false;main.post(new Runnable(){public void run(){if(!connecting&&!closing)scan();}});}
    @Override protected void onDestroy(){destroyed=true;main.removeCallbacksAndMessages(null);if(registered)unregisterReceiver(receiver);Session s=session;session=null;if(s!=null)s.abort();usbWorker.shutdown();surface.close();super.onDestroy();}
}
