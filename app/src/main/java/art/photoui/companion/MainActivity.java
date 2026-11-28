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

/** Native all-mode USB monitor. No browser, media gallery or camera-control bridge. */
public final class MainActivity extends Activity {
    private static final String PERMISSION="art.photoui.companion.USB_PERMISSION";
    private final Handler main=new Handler(Looper.getMainLooper());
    private final ScheduledExecutorService usbWorker=Executors.newSingleThreadScheduledExecutor();
    private UsbManager usb;private UsbDevice candidate;private volatile Session session;
    private volatile boolean destroyed,paused,connecting,closing;private boolean registered;
    private VideoSurface surface;private TextView message,stats,heading,recBadge,sideInfo;private MonitorIcon connect,peak,hist,settings,gridIcon;private MonitorHistogram histogramView;
    private final View[] infoRows=new View[5];private final TextView[] infoValues=new TextView[5];
    private PhotoWorkflow workflow;private boolean firstResume=true,automaticConnect;private volatile Long lastMode;private boolean filterEdges=true;
    private android.content.SharedPreferences preferences;private int peakSize=2,peakDensity=5,gridMode;
    private final String[] fieldKeys={"mode","shutter","aperture","iso","ev","wb","focus","lens","battery","card","stats"};
    private final String[] fieldLabels={"โหมดกล้อง","ชัตเตอร์","รูรับแสง","ISO ที่ Canon รายงาน (Auto ไม่ใช่ค่าที่วัดจริง)","EV","White balance","ระบบโฟกัส","ชื่อเลนส์ (ไม่ใช่ระยะซูมปัจจุบัน)","ระดับแบตกล้อง","พื้นที่การ์ดว่าง (อ่านทุก 10 วินาที)","สถิติ USB / รับ / แสดง fps"};
    private final boolean[] visibleFields=new boolean[11];
    private RecSample pendingSample;private boolean sampleDialog;
    private boolean peaking,histogram;private volatile String state="ต่อ Canon 600D ด้วย USB OTG · มอนิเตอร์ทุกโหมดที่กล้องส่ง Live View";
    private volatile String metrics="12 fps เป้ารับ · ยังไม่มีผลวัดจริง";private volatile long lastPresented;
    private final ArrayDeque<String> diagnostics=new ArrayDeque<String>();
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private synchronized void log(String text){if(diagnostics.size()>=40)diagnostics.removeFirst();diagnostics.addLast(text);}
    private void state(String text){state=text;log(text);}
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);preferences=getSharedPreferences("monitor",MODE_PRIVATE);peakSize=preferences.getInt("peakSize",2);peakDensity=preferences.getInt("peakDensity",5);filterEdges=preferences.getBoolean("filterEdges",true);workflow=new PhotoWorkflow(preferences.getBoolean("returnedToCamera",false));gridMode=preferences.getInt("gridMode",0);for(int i=0;i<visibleFields.length;i++)visibleFields[i]=preferences.getBoolean(fieldKeys[i],i!=10);if(!preferences.getBoolean("railLayoutV1",false)){visibleFields[10]=false;preferences.edit().putBoolean("stats",false).putBoolean("railLayoutV1",true).remove("clock").apply();}usb=(UsbManager)getSystemService(USB_SERVICE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN);
        MonitorScreen root=new MonitorScreen(this);root.setBackgroundColor(Color.BLACK);
        surface=new VideoSurface(this,new VideoSurface.Listener(){
            public void presented(long usbMs,long decodeMs,long drawMs,long ageMs){Session s=session;if(s==null||!s.videoEligible||paused)return;
                lastPresented=SystemClock.elapsedRealtime();s.displayed.incrementAndGet();s.lastUsb=usbMs;s.lastDecode=decodeMs;s.lastDraw=drawMs;s.lastAge=ageMs;
            }
            public void failed(String text){Session s=session;if(s!=null){s.videoEligible=false;state(text);}}
        });root.addView(surface,new FrameLayout.LayoutParams(-1,-1));
        message=new TextView(this);message.setTextColor(Color.rgb(218,230,236));message.setTextSize(19);message.setGravity(Gravity.CENTER);message.setPadding(dp(25),dp(50),dp(25),dp(65));
        root.addView(message,new FrameLayout.LayoutParams(-1,-1));
        LinearLayout left=new LinearLayout(this);left.setOrientation(LinearLayout.VERTICAL);left.setPadding(dp(6),dp(8),dp(4),dp(6));left.setBackgroundColor(Color.BLACK);
        heading=new TextView(this);heading.setText("—");heading.setTextSize(15);heading.setSingleLine(true);heading.setEllipsize(android.text.TextUtils.TruncateAt.END);heading.setTextColor(Color.WHITE);heading.setGravity(Gravity.CENTER);left.addView(heading,new LinearLayout.LayoutParams(-1,dp(28)));
        recBadge=new TextView(this);recBadge.setText("● REC");recBadge.setTextSize(14);recBadge.setTextColor(0xffff6855);recBadge.setGravity(Gravity.CENTER);left.addView(recBadge);
        sideInfo=new TextView(this);sideInfo.setTextSize(10);sideInfo.setTextColor(0xffadc2cd);sideInfo.setGravity(Gravity.CENTER);left.addView(sideInfo,new LinearLayout.LayoutParams(-1,-2));
        histogramView=new MonitorHistogram(this);left.addView(histogramView,new LinearLayout.LayoutParams(-1,dp(52)));
        String[] captions={"Shutter / f","ISO","EV / WB","Focus","Lens"};for(int i=0;i<5;i++){LinearLayout row=new LinearLayout(this);row.setOrientation(LinearLayout.VERTICAL);row.setPadding(0,dp(3),0,dp(2));TextView title=new TextView(this);title.setText(captions[i]);title.setTextSize(10);title.setTextColor(0xff8fa7b3);row.addView(title);TextView value=new TextView(this);value.setTextSize(i==4?12:14);value.setTextColor(0xffe4eced);row.addView(value);infoRows[i]=row;infoValues[i]=value;left.addView(row);}
        stats=new TextView(this);stats.setTextColor(0xff8fa7b3);stats.setTextSize(9);stats.setGravity(Gravity.CENTER_VERTICAL);stats.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){copyDiagnostics();return true;}});left.addView(stats,new LinearLayout.LayoutParams(-1,-2));ScrollView leftScroll=new ScrollView(this);leftScroll.setFillViewport(true);leftScroll.addView(left);root.addView(leftScroll);
        LinearLayout rail=new LinearLayout(this);rail.setOrientation(LinearLayout.VERTICAL);rail.setPadding(dp(4),dp(10),dp(4),dp(10));rail.setBackgroundColor(Color.BLACK);
        connect=new MonitorIcon(this,MonitorIcon.POWER,"เชื่อมต่อ",new View.OnClickListener(){public void onClick(View v){if(session!=null){returnCamera("คืนการควบคุมให้กล้อง · ปรับค่าหรือกดดูภาพที่กล้อง แล้วแตะมอนิเตอร์เพื่อกลับมา");}else{workflow.startMonitor();preferences.edit().putBoolean("returnedToCamera",false).apply();scan(false);}}});
        settings=new MonitorIcon(this,MonitorIcon.SETTINGS,"แสดงผล",new View.OnClickListener(){public void onClick(View v){displayMenu();}});
        peak=new MonitorIcon(this,MonitorIcon.PEAKING,"Peaking",new View.OnClickListener(){public void onClick(View v){peaking=!peaking;surface.overlays(peaking,histogram);peak.setActivated(peaking);peak.setContentDescription(peaking?"Peaking เปิด":"Peaking ปิด");}});
        hist=new MonitorIcon(this,MonitorIcon.HISTOGRAM,"Histogram",new View.OnClickListener(){public void onClick(View v){histogram=!histogram;surface.overlays(peaking,histogram);hist.setActivated(histogram);hist.setContentDescription(histogram?"Histogram เปิด":"Histogram ปิด");}});
        gridIcon=new MonitorIcon(this,MonitorIcon.GRID,"ตาราง",new View.OnClickListener(){public void onClick(View v){choice("เส้นตาราง",new String[]{"ปิด","จุดตัด 3×3","ตาราง 4×4"},gridMode,3);}});
        for(View control:new View[]{connect,settings,peak,hist,gridIcon})rail.addView(control,new LinearLayout.LayoutParams(-1,0,1));root.addView(rail);
        surface.filterStrongEdges(filterEdges);surface.displayOptions(peakSize,peakDensity,gridMode);gridIcon.setActivated(gridMode>0);
        root.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){public WindowInsets onApplyWindowInsets(View v,WindowInsets i){
            if(Build.VERSION.SDK_INT>=30){android.graphics.Insets b=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(b.left,b.top,b.right,b.bottom);}
            else v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;
        }});setContentView(root);
        IntentFilter f=new IntentFilter(PERMISSION);f.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,f,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(receiver,f);registered=true;
        main.post(ui);usbWorker.schedule(tick,200,TimeUnit.MILLISECONDS);
    }
    private final Runnable ui=new Runnable(){public void run(){if(destroyed)return;
        Session s=session;long now=SystemClock.elapsedRealtime();boolean playing=s!=null&&s.videoEligible&&!paused&&now-lastPresented<1500&&lastPresented>0;
        if(!playing&&s!=null&&s.videoEligible&&lastPresented>0&&now-lastPresented>=1500){s.videoEligible=false;surface.clear();state("ภาพค้าง · รอภาพใหม่จากกล้อง");}
        message.setVisibility(playing?View.GONE:View.VISIBLE);message.setText(state);
        String mode=s==null?"—":CameraModes.label(s.readout.get(0xd105));heading.setText(visibleFields[0]?mode:"");heading.setTextSize(mode.length()>8?12:15);
        recBadge.setVisibility(s!=null&&s.recording&&Long.valueOf(20).equals(s.readout.get(0xd105))?View.VISIBLE:View.GONE);
        String extra="";if(s!=null){if(visibleFields[9]&&CameraFields.capacity(s.cardFree)!=null)extra+=CameraFields.capacity(s.cardFree)+(s.cardAt>=0&&now-s.cardAt>20000?" (ล่าสุด "+((now-s.cardAt)/1000)+"s)":"");if(visibleFields[8]&&CameraFields.battery(s.readout.get(0xd111))!=null)extra+=(extra.isEmpty()?"":"\n")+CameraFields.battery(s.readout.get(0xd111));}sideInfo.setText(extra);
        connect.setActivated(s!=null);connect.label(s==null?"มอนิเตอร์":"คืนกล้อง");connect.setEnabled(!connecting&&!closing&&!paused);
        if(s!=null&&now-s.statsAt>=1000){long elapsed=Math.max(1,now-s.statsAt);metrics=String.format(Locale.US,"รับ %.1f / แสดง %.1f fps · USB %d ms\nDecode %d · Draw %d · หลังรับ→ส่งจอ %d ms",s.received.getAndSet(0)*1000.0/elapsed,s.displayed.getAndSet(0)*1000.0/elapsed,s.lastUsb,s.lastDecode,s.lastDraw,s.lastAge);s.statsAt=now;}
        updateInfo(s);
        stats.setText(metrics);stats.setVisibility(visibleFields[10]?View.VISIBLE:View.GONE);histogramView.setVisibility(histogram&&playing?View.VISIBLE:View.GONE);histogramView.data(surface.histogramData());main.postDelayed(this,500);
    }};
    private final BroadcastReceiver receiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){
        if(PERMISSION.equals(i.getAction())){if(candidate!=null&&usb.hasPermission(candidate)){if(!paused)open(candidate);else connecting=false;}else{connecting=false;state("ไม่ได้รับสิทธิ์ USB · กดเชื่อมต่อเพื่อลองใหม่");}}
        else if(UsbManager.ACTION_USB_DEVICE_DETACHED.equals(i.getAction())){UsbDevice d=i.getParcelableExtra(UsbManager.EXTRA_DEVICE);Session s=session;if(candidate!=null&&d!=null&&candidate.getDeviceId()==d.getDeviceId()){candidate=null;connecting=false;}if(s!=null&&d!=null&&s.device.getDeviceId()==d.getDeviceId())disconnect(true);}
    }};
    private void scan(boolean automatic){
        if(destroyed||paused||connecting||closing||session!=null)return;
        candidate=null;for(UsbDevice d:usb.getDeviceList().values())if(d.getVendorId()==0x04a9&&d.getProductId()==0x3218){candidate=d;break;}
        if(candidate==null){state("ยังไม่พบ 600D · ตรวจสาย USB Mini-B / OTG และเปิดกล้อง");return;}
        automaticConnect=automatic;connecting=true;state("กำลังเชื่อมต่อ Canon 600D…");
        if(usb.hasPermission(candidate))open(candidate);
        else usb.requestPermission(candidate,PendingIntent.getBroadcast(this,0,new Intent(PERMISSION).setPackage(getPackageName()),PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
    }
    private void open(final UsbDevice device){if(destroyed||session!=null)return;connecting=true;
        usbWorker.execute(new Runnable(){public void run(){Session s=null;try{
            if(destroyed||paused)return;s=new Session(device);session=s;s.start();lastMode=s.camera.properties.get(0xd105);if(!PhotoWorkflow.autoConnectMayStartPreview(automaticConnect,lastMode)){returnCamera("โหมดภาพนิ่ง · กล้องพร้อมปรับค่าและดูภาพ แตะมอนิเตอร์เมื่อต้องการ Live View");return;}if(s!=session||destroyed||paused)return;
            state("เชื่อมต่อแล้ว · กำลังรอ Live View");
        }catch(Exception e){if(s!=null){if(session==s)session=null;try{s.close();}catch(Exception cleanup){s.abort();}}state("เชื่อมต่อไม่สำเร็จ · "+e.getMessage());}
        finally{if(s!=null&&(paused||destroyed)&&session==s){session=null;try{s.close();}catch(Exception ignored){s.abort();}}connecting=false;}}});
    }
    private final Runnable tick=new Runnable(){public void run(){
        if(destroyed)return;long started=SystemClock.elapsedRealtime(),next=200;Session s=session;
        try{if(s!=null&&!paused&&!connecting&&!s.cancelled){long requested;try{requested=s.monitor.step();}finally{s.deliverSample();}next=PreviewMonitor.delay(SystemClock.elapsedRealtime()-started,requested);}}
        catch(PreviewMonitor.ReturnCamera e){returnCamera(e.getMessage());}
        catch(Ptp.Rejected e){if(e.code==0x2019||e.code==0xa102){if(s!=null){s.clear("กล้องยังไม่พร้อม · รอเฟรมใหม่");}next=100;}else fail(s,e);}
        catch(Exception e){fail(s,e);}
        finally{if(!destroyed)try{usbWorker.schedule(this,next,TimeUnit.MILLISECONDS);}catch(RejectedExecutionException ignored){}}
    }};
    private void fail(Session s,Exception e){if(s!=null&&s==session){session=null;s.abort();surface.clear();lastPresented=0;metrics="ไม่มีการรับภาพ · กดเชื่อมต่อเพื่อลองใหม่";state("USB หยุดตอบสนอง · "+e.getMessage()+" · กดเชื่อมต่อใหม่");}}
    private void returnCamera(String text){workflow.returnCamera();preferences.edit().putBoolean("returnedToCamera",true).apply();Session s=session;if(s!=null)s.returnControls=true;disconnect(false);state(text);}
    private void disconnect(boolean detached){final Session s=session;session=null;lastPresented=0;surface.clear();metrics="12 fps เป้ารับ · ยังไม่มีผลวัดจริง";
        state(detached?"ถอดสาย USB แล้ว":"หยุดรับภาพ · แตะมอนิเตอร์เพื่อรับ Live View");if(s==null)return;
        s.videoEligible=false;if(detached){s.abort();return;}closing=true;
        usbWorker.execute(new Runnable(){public void run(){try{s.close();}catch(Exception e){log("EVF cleanup: "+e.getMessage());if(s.returnControls)state("คืนการควบคุมไม่สมบูรณ์ · ถอดสาย USB ก่อนปรับค่าหรือดูภาพที่กล้อง");}finally{s.abort();closing=false;}}});
    }
    private void saveDisplay(){android.content.SharedPreferences.Editor e=preferences.edit();for(int i=0;i<visibleFields.length;i++)e.putBoolean(fieldKeys[i],visibleFields[i]);e.putInt("peakSize",peakSize).putInt("peakDensity",peakDensity).putInt("gridMode",gridMode).putBoolean("filterEdges",filterEdges).apply();surface.filterStrongEdges(filterEdges);surface.displayOptions(peakSize,peakDensity,gridMode);gridIcon.setActivated(gridMode>0);Session s=session;if(s!=null&&s.monitor!=null)s.monitor.cardReadout=visibleFields[9];}
    private String[] fieldMenuLabels(){Session s=session;String[] labels=fieldLabels.clone();for(int i=0;i<labels.length;i++){String value=null;if(i==10)value="สถิติสำหรับวินิจฉัย เปิดเองเมื่อต้องการ";else if(s!=null){java.util.Map<Integer,Long> v=s.readout;int property=i==1?0xd102:i==2?0xd101:i==3?0xd103:i==4?0xd104:0;if(property!=0&&v.containsKey(property))value=ExposureReadout.label(property,v.get(property));if(i==0&&s.previewReady)value=CameraModes.label(v.get(0xd105));if(i==5)value=CameraFields.whiteBalance(v.get(0xd109));if(i==6)value=CameraFields.focus(v.get(0xd108));if(i==7)value=s.lens;if(i==8)value=CameraFields.battery(v.get(0xd111));if(i==9)value=CameraFields.capacity(s.cardFree);}labels[i]+=" — "+(value==null?"ยังไม่ได้รับค่าปัจจุบัน":value);}return labels;}
    private void displayMenu(){String[] options={"เลือกข้อมูลบนจอ","ขนาด Peaking","ความหนาแน่น Peaking","เลือกเส้นตาราง","แหล่งข้อมูลและค่าที่ยังไม่รองรับ","เก็บตัวอย่างเมื่อรูปแบบภาพไม่รองรับ","กรองขอบใหญ่ใน Peaking: "+(filterEdges?"เปิด":"ปิด")};new AlertDialog.Builder(this).setTitle("แสดงผลมอนิเตอร์").setItems(options,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int item){
        if(item==0)new AlertDialog.Builder(MainActivity.this).setTitle("เปิด/ปิดข้อมูล · ค่าเมื่อเปิดเมนู").setMultiChoiceItems(fieldMenuLabels(),visibleFields,new DialogInterface.OnMultiChoiceClickListener(){public void onClick(DialogInterface box,int i,boolean checked){visibleFields[i]=checked;saveDisplay();}}).setPositiveButton("เสร็จ",null).show();
        if(item==1)choice("ขนาดขอบ Peaking",new String[]{"ละเอียด 1×1","มาตรฐาน 2×2","ชัดเจน 3×3"},peakSize-1,1);
        if(item==2)choice("ความหนาแน่นจุด Peaking",new String[]{"น้อย 0.5%","ปกติ 1%","มาก 2%","สูง 3%"},peakDensity==5?0:peakDensity==10?1:peakDensity==20?2:3,2);
        if(item==3)choice("เส้นตาราง",new String[]{"ปิด","จุดตัด 3×3","ตาราง 4×4"},gridMode,3);
        if(item==5)requestSample();if(item==6){filterEdges=!filterEdges;saveDisplay();}
        if(item==4)new AlertDialog.Builder(MainActivity.this).setTitle("แหล่งข้อมูล").setMessage("Peaking ใช้หลัก Laplacian, กรองขอบใหญ่ และเกณฑ์ปรับตามภาพ อ้างอิงแนวทาง ML แต่คำนวณเองจากภาพ USB ไม่ใช่เส้นจาก ML โดยตรง\n\nค่ากล้องอ่านจาก Canon PTP เท่านั้น ค่าไม่ส่ง/ไม่รู้จักจะแจ้งว่าไม่มีข้อมูล ไม่แทนด้วยค่าค้าง\n\nISO Auto ไม่ใช่ actual ISO ของ ML\nชื่อเลนส์ไม่ใช่ทางยาวโฟกัสปัจจุบัน\nไม่มีนาฬิกามือถือหรือเวลาที่เหลือแบบเดา\nSD ว่างอ่าน StorageInfo ทุก 10 วินาที\n\nอุณหภูมิ, actual Auto ISO, actual shutter เมื่อ Canon ไม่ส่ง, ระยะเลนส์ปัจจุบัน, ชื่อไฟล์ REC, fps ที่บันทึกจริง และพื้นที่กราฟิก ML ทั้งจอ ยังต้องมีตัวส่งฝั่ง ML จึงไม่ทำเมนูตัวเลขเหล่านี้ในรุ่นนี้").setPositiveButton("เข้าใจแล้ว",null).show();
    }}).show();}
    private void choice(String title,String[] values,int selected,final int type){new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(values,selected,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int value){if(type==1)peakSize=value+1;if(type==2)peakDensity=new int[]{5,10,20,30}[value];if(type==3)gridMode=value;saveDisplay();d.dismiss();}}).setNegativeButton("ยกเลิก",null).show();}
    private void updateInfo(Session s){
        java.util.Map<Integer,Long> v=s==null?java.util.Collections.<Integer,Long>emptyMap():s.readout;
        String shutter=ExposureReadout.label(0xd102,v.containsKey(0xd102)?v.get(0xd102):-1),av=ExposureReadout.label(0xd101,v.containsKey(0xd101)?v.get(0xd101):-1),iso=ExposureReadout.label(0xd103,v.containsKey(0xd103)?v.get(0xd103):-1),ev=ExposureReadout.label(0xd104,v.containsKey(0xd104)?v.get(0xd104):-1);
        String wb=CameraFields.whiteBalance(v.get(0xd109)),focus=CameraFields.focus(v.get(0xd108));
        String[] values={(visibleFields[1]?(shutter==null?"—":shutter):"")+(visibleFields[1]&&visibleFields[2]?" / ":"")+(visibleFields[2]?(av==null?"f/—":av):""),iso==null?"—":iso,(visibleFields[4]?(ev==null?"—":ev):"")+(visibleFields[4]&&visibleFields[5]?"\n":"")+(visibleFields[5]?(wb==null?"WB —":wb):""),focus==null?"—":focus,s==null||s.lens==null?"—":s.lens};
        boolean[] shown={visibleFields[1]||visibleFields[2],visibleFields[3],visibleFields[4]||visibleFields[5],visibleFields[6],visibleFields[7]};for(int i=0;i<5;i++){infoRows[i].setVisibility(s!=null&&shown[i]?View.VISIBLE:View.GONE);infoValues[i].setText(values[i]);}
    }
    private String selectedFields(Session s){java.util.Map<Integer,Long> v=s.readout;String[] entries={CameraModes.label(v.get(0xd105)),ExposureReadout.label(0xd102,v.containsKey(0xd102)?v.get(0xd102):-1),ExposureReadout.label(0xd101,v.containsKey(0xd101)?v.get(0xd101):-1),ExposureReadout.label(0xd103,v.containsKey(0xd103)?v.get(0xd103):-1),ExposureReadout.label(0xd104,v.containsKey(0xd104)?v.get(0xd104):-1),CameraFields.whiteBalance(v.get(0xd109)),CameraFields.focus(v.get(0xd108)),s.lens,CameraFields.battery(v.get(0xd111)),CameraFields.capacity(s.cardFree)};
        String[] missing={"Movie","Shutter —","f/—","ISO —","EV —","WB —","Focus —","Lens —","แบต ไม่ส่งค่า","SD ไม่มีข้อมูล"};StringBuilder text=new StringBuilder();for(int i=1;i<8;i++)if(visibleFields[i]){if(text.length()>0)text.append(" · ");String t=entries[i]==null?missing[i]:entries[i];if(i==1&&entries[i]!=null)t="Shutter "+t;if(i==3&&entries[i]!=null)t="ISO "+t;text.append(t);}return text.toString();}
    private void requestSample(){
        if(session==null||sampleDialog)return;
        new AlertDialog.Builder(this).setTitle("เก็บตัวอย่างช่วง REC").setMessage("กด REC ที่กล้องให้เกิดหน้าจอดำก่อน แล้วเก็บข้อมูลหนึ่งเฟรม ไฟล์อาจมีภาพที่กล้องเห็น บันทึก ZIP แล้วส่งให้ผู้พัฒนาเพื่อตรวจรูปแบบภาพ").setNegativeButton("ยกเลิก",null).setPositiveButton("เก็บและเลือกที่บันทึก",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int which){final Session s=session;if(s==null||s.cancelled)return;usbWorker.execute(new Runnable(){public void run(){if(s==session&&!s.cancelled){s.camera.sampleRequested=true;state("รอตัวอย่าง REC ที่ไม่ใช่ JPEG · เมื่อได้แล้วจะเปิดหน้าบันทึก");}}});}}).show();
    }
    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);if(request!=51)return;sampleDialog=false;final RecSample saved=pendingSample;pendingSample=null;
        if(result!=RESULT_OK||data==null||data.getData()==null||saved==null)return;final Uri uri=data.getData();
        usbWorker.execute(new Runnable(){public void run(){try(OutputStream out=getContentResolver().openOutputStream(uri,"w")){if(out==null)throw new IOException("เปิดไฟล์ไม่ได้");saved.write(out);main.post(new Runnable(){public void run(){if(!destroyed)Toast.makeText(MainActivity.this,"บันทึก ZIP แล้ว · ส่งไฟล์นี้กลับในแชต",Toast.LENGTH_LONG).show();}});}catch(Exception e){log("บันทึกตัวอย่างไม่สำเร็จ: "+e.getMessage());main.post(new Runnable(){public void run(){if(!destroyed)Toast.makeText(MainActivity.this,"บันทึกตัวอย่างไม่สำเร็จ",Toast.LENGTH_LONG).show();}});}}});
    }
    private void copyDiagnostics(){StringBuilder b=new StringBuilder("600D Video Monitor 0.8.0\nAndroid "+Build.VERSION.RELEASE+" / "+Build.MANUFACTURER+" "+Build.MODEL+"\n");b.append(metrics).append('\n');Session s=session;if(s!=null)b.append(s.exposureText).append('\n').append(s.camera==null?"":s.camera.frameSummary).append('\n');synchronized(this){for(String line:diagnostics)b.append(line).append('\n');}
        ((android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("600D diagnostics",b.toString()));Toast.makeText(this,"คัดลอกสถานะแล้ว",Toast.LENGTH_SHORT).show();}
    private final class Session implements PreviewMonitor.Output {
        final UsbDevice device;final UsbDeviceConnection connection;final UsbInterface iface;final Ptp ptp;
        EosCamera camera;PreviewMonitor monitor;boolean opened,remote,eventMode,returnControls;volatile boolean cancelled,videoEligible,recording,previewReady;
        volatile java.util.Map<Integer,Long> readout=java.util.Collections.emptyMap();volatile String lens;volatile long cardFree=-1,cardAt=-1;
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
            if(!camera.canLive())throw new IOException("กล้องไม่ประกาศรองรับ USB Live View");camera.requestLiveProperties();monitor=new PreviewMonitor(camera,clock,this);monitor.cardReadout=visibleFields[9];timeout=1000;log(info.model+" firmware "+info.version);
        }
        public void frame(byte[] jpeg,long at,long ms){if(this!=session||paused||cancelled)return;received.incrementAndGet();videoEligible=true;surface.offer(jpeg,at,ms);}
        public void clear(String text){if(this!=session)return;previewReady=camera!=null&&camera.previewMode();if(camera!=null){readout=new java.util.HashMap<Integer,Long>(camera.properties);exposureText=ExposureReadout.summary(readout);}videoEligible=false;surface.clear();lastPresented=0;metrics="12 fps เป้ารับ · รอภาพจากกล้อง";state(text);}
        public void status(boolean rec){lastMode=camera.properties.get(0xd105);recording=rec;previewReady=camera.previewMode();if(!readout.equals(camera.properties))readout=new java.util.HashMap<Integer,Long>(camera.properties);lens=camera.lensName;cardFree=camera.freeCardBytes;cardAt=camera.freeCardAt;exposureText=ExposureReadout.summary(readout);}
        void deliverSample(){if(camera==null||camera.sample==null)return;final RecSample captured=camera.sample;camera.sample=null;
            main.post(new Runnable(){public void run(){if(destroyed||sampleDialog)return;pendingSample=captured;sampleDialog=true;
                try{startActivityForResult(new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/zip").putExtra(Intent.EXTRA_TITLE,"600D-REC-sample.zip"),51);}catch(Exception e){sampleDialog=false;pendingSample=null;state("เปิดหน้าบันทึกไม่ได้ · "+e.getMessage());}
            }});
        }
        void close()throws IOException{if(cancelled)return;timeout=1000;IOException error=null;
            try{if(monitor!=null)monitor.close();}catch(IOException e){error=e;}
            try{if(returnControls&&camera!=null)camera.returnStillControls();}catch(IOException e){if(error==null)error=e;}
            try{if(eventMode)call(0x9115,0);}catch(IOException e){if(error==null)error=e;}
            try{if(remote)call(0x9114,0);}catch(IOException e){if(error==null)error=e;}
            try{if(opened)call(0x1003);}catch(IOException e){if(error==null)error=e;}finally{abort();}if(error!=null)throw error;
        }
        void abort(){if(cancelled)return;cancelled=true;videoEligible=false;try{connection.releaseInterface(iface);}finally{connection.close();}}

    }
    @Override protected void onPause(){paused=true;if(session!=null)disconnect(false);super.onPause();}
    @Override protected void onResume(){super.onResume();paused=false;main.post(new Runnable(){public void run(){boolean initial=firstResume;firstResume=false;if(!connecting&&!closing&&workflow.autoResume(lastMode,initial))scan(true);}});}
    @Override protected void onDestroy(){destroyed=true;main.removeCallbacksAndMessages(null);if(registered)unregisterReceiver(receiver);Session s=session;session=null;if(s!=null)s.abort();usbWorker.shutdown();surface.close();super.onDestroy();}
}
