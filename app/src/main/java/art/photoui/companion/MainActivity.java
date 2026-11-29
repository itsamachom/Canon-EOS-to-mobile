package art.photoui.companion;

import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.hardware.usb.*;
import android.os.*;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/** HDMI video monitor. Only UVC capture interfaces are opened; no camera protocol exists here. */
public final class MainActivity extends Activity {
    private static final String USB_PERMISSION="art.photoui.companion.USB_PERMISSION";
    private final Handler main=new Handler(Looper.getMainLooper());
    private UsbManager usb;
    private SharedPreferences preferences;
    private UsbDevice candidate;
    private volatile HdmiSession session;
    private HdmiSession retiring;
    private volatile boolean paused=true,destroyed;
    private boolean wanted,connecting,pendingCamera,pendingUsb,registered;
    private long permissionGeneration;
    private VideoSurface surface;
    private MonitorScreen screen;
    private MonitorIcon connect,peak,hist,gridIcon,zebraIcon,zoomIcon,settings,insetIcon;
    private View leftDrawer,rightDrawer;private int palette,panelOpacity=65,backdrop;
    private Button profileButton;
    private MonitorIcon menuButton;private boolean controlsShown=true,wasPlaying;private long controlsUntil;
    private TextView message,sideInfo,stats;
    private MonitorHistogram histogramView;
    private boolean peaking,histogram,showStats,lowBandwidth,guardBars,filterEdges=true;
    private int aspect,peakSize=1,peakDensity=5,gridMode;
    private int profile,stretch=100,zebraLevel=95,scopeMode,zoom=1;private boolean zebra;
    private boolean autoAspect,inset=true;private int insetZoom=4,insetArea=10;
    private final int[] profileAspects={0,1},profileStretch={100,100};
    private volatile String state="HDMI Video Monitor\nตั้งกล้องเป็นโหมดวิดีโอ ต่อ HDMI Capture แล้วแตะเริ่ม\nกด REC ที่ตัวกล้อง";
    private volatile String metrics="ยังไม่มีผลวัด";
    private volatile long lastPresented;
    private final ArrayDeque<String> diagnostics=new ArrayDeque<String>();

    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private synchronized void state(String text){state=text;if(diagnostics.size()>=50)diagnostics.removeFirst();diagnostics.addLast(SystemClock.elapsedRealtime()+" "+text);}
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        preferences=getSharedPreferences("monitor",MODE_PRIVATE);
        // Old Canon/auto-connect settings are deliberately never read.
        aspect=HdmiAspect.choice(preferences.getInt("hdmiAspect",0));guardBars=preferences.getBoolean("hdmiBarGuard",false);
        lowBandwidth=preferences.getBoolean("lowBandwidth",false);showStats=preferences.getBoolean("stats",false);
        peakSize=Math.max(1,Math.min(3,preferences.getInt("peakSize",1)));peakDensity=preferences.getInt("peakDensity",5);
        filterEdges=preferences.getBoolean("filterEdges",true);gridMode=Math.max(0,Math.min(2,preferences.getInt("gridMode",0)));
        if(!preferences.getBoolean("hdmiVideoOnlyV1",false)){aspect=0;guardBars=false;lowBandwidth=false;showStats=false;preferences.edit().putBoolean("hdmiVideoOnlyV1",true).apply();}
        profileAspects[0]=HdmiAspect.choice(preferences.getInt("aspectA",aspect));profileAspects[1]=HdmiAspect.choice(preferences.getInt("aspectB",1));
        for(int i=0;i<2;i++)profileStretch[i]=Math.max(75,Math.min(150,preferences.getInt(i==0?"stretchA":"stretchB",100)));
        aspect=profileAspects[0];stretch=profileStretch[0];zebraLevel=Math.max(70,Math.min(100,preferences.getInt("zebraLevel",95)));
        inset=preferences.getBoolean("focusInset",true);insetZoom=preferences.getInt("focusInsetZoom",4)==2?2:4;
        insetArea=preferences.getInt("focusInsetArea",10);palette=Math.max(0,Math.min(3,preferences.getInt("palette",0)));panelOpacity=Math.max(0,Math.min(100,preferences.getInt("panelOpacity",65)));backdrop=Math.max(0,Math.min(3,preferences.getInt("backdrop",0)));
        usb=(UsbManager)getSystemService(USB_SERVICE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN);
        controlsUntil=SystemClock.elapsedRealtime()+5000;
        screen=new MonitorScreen(this);screen.setBackgroundColor(Color.BLACK);
        surface=new VideoSurface(this,new VideoSurface.Listener(){
            public void presented(long source,long decode,long draw,long age){HdmiSession s=session;if(s==null||s.token!=source||paused||destroyed)return;s.eligible=true;lastPresented=SystemClock.elapsedRealtime();s.displayed.incrementAndGet();s.decode=decode;s.draw=draw;s.age=age;}
            public void dimensions(long source,final int w,final int h){final HdmiSession s=session;if(s==null||s.token!=source||paused||destroyed)return;s.width=w;s.height=h;main.post(new Runnable(){public void run(){if(session==s&&!destroyed)applyAspect();}});}
            public void automatic(final long source,final int detected){main.post(new Runnable(){public void run(){HdmiSession s=session;if(destroyed||paused||!autoAspect||s==null||s.token!=source||profile==detected)return;profile=detected;aspect=profileAspects[profile];stretch=profileStretch[profile];zoom=1;applyDisplay();}});}
            public void learned(final long source,final int learned){main.post(new Runnable(){public void run(){HdmiSession s=session;if(destroyed||paused||s==null||s.token!=source)return;if(learned>1){Toast.makeText(MainActivity.this,"ขนาดภาพเปลี่ยนระหว่างเรียนรู้ · กรุณาลองใหม่",Toast.LENGTH_LONG).show();return;}saveCalibration(learned);autoAspect=surface.aspectDetector.ready();applyDisplay();Toast.makeText(MainActivity.this,autoAspect?"เรียนรู้ครบ · เปิดสลับอัตโนมัติแบบทดลองแล้ว":"เก็บภาพ "+(learned==0?"A":"B")+" แล้ว · ต้องมีขอบต่างกันชัดทั้งสองแบบ",Toast.LENGTH_LONG).show();}});}
            public void failed(long source,String text){HdmiSession s=session;if(s!=null&&s.token==source&&!paused&&!destroyed){s.eligible=false;state(text);}}
        });restoreCalibration();surface.setOnClickListener(new View.OnClickListener(){public void onClick(View v){showControls(!controlsShown);}});surface.setContentDescription("ภาพ HDMI · แตะเพื่อแสดงหรือซ่อนเครื่องมือ");screen.addView(surface);
        message=new TextView(this);message.setTextColor(0xffdae6ec);message.setTextSize(17);message.setGravity(Gravity.CENTER);message.setPadding(dp(16),dp(12),dp(16),dp(12));screen.addView(message);
        LinearLayout left=new LinearLayout(this);left.setOrientation(LinearLayout.VERTICAL);left.setPadding(dp(4),dp(4),dp(4),dp(4));
        TextView title=new TextView(this);title.setText("HDMI");title.setTextSize(14);title.setTextColor(Color.WHITE);title.setGravity(Gravity.CENTER);left.addView(title);
        sideInfo=new TextView(this);sideInfo.setTextSize(10);sideInfo.setTextColor(0xffadc2cd);sideInfo.setPadding(0,dp(8),0,dp(8));left.addView(sideInfo);
        profileButton=new Button(this);profileButton.setAllCaps(false);profileButton.setTextSize(11);profileButton.setMinHeight(dp(48));profileButton.setContentDescription("สลับโปรไฟล์สัดส่วนภาพ A/B ไม่ใช่ปุ่ม REC");profileButton.setOnClickListener(new View.OnClickListener(){public void onClick(View v){switchProfile();}});profileButton.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){aspectMenu();return true;}});left.addView(profileButton,new LinearLayout.LayoutParams(-1,dp(48)));
        histogramView=new MonitorHistogram(this);histogramView.setBackgroundColor(0xc0000000);
        stats=new TextView(this);stats.setTextSize(9);stats.setTextColor(0xff8fa7b3);stats.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){copyDiagnostics();return true;}});left.addView(stats);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xdc000000);scroll.setFillViewport(true);scroll.addView(left);screen.addView(scroll);leftDrawer=scroll;
        LinearLayout rail=new LinearLayout(this);rail.setOrientation(LinearLayout.VERTICAL);rail.setPadding(dp(2),dp(6),dp(2),dp(6));
        connect=new MonitorIcon(this,MonitorIcon.POWER,"เริ่ม",new View.OnClickListener(){public void onClick(View v){if(wanted||session!=null||connecting){wanted=false;cancelPending();stopSession();state("หยุดรับภาพแล้ว · แตะเริ่มเพื่อเชื่อมต่อ Capture");}else{wanted=true;tryConnect();}}});
        settings=new MonitorIcon(this,MonitorIcon.SETTINGS,"แสดงผล",new View.OnClickListener(){public void onClick(View v){displayMenu();}});
        peak=new MonitorIcon(this,MonitorIcon.PEAKING,"Peaking",new View.OnClickListener(){public void onClick(View v){peaking=!peaking;peak.setActivated(peaking);applyDisplay();}});
        hist=new MonitorIcon(this,MonitorIcon.HISTOGRAM,"กราฟ",new View.OnClickListener(){public void onClick(View v){scopeMenu();}});
        gridIcon=new MonitorIcon(this,MonitorIcon.GRID,"ตาราง",new View.OnClickListener(){public void onClick(View v){choice("เส้นตาราง",new String[]{"ปิด","3×3","4×4"},gridMode,3);}});
        gridIcon.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){aspectMenu();return true;}});
        zebraIcon=new MonitorIcon(this,MonitorIcon.ZEBRA,"Zebra",new View.OnClickListener(){public void onClick(View v){zebra=!zebra;applyDisplay();}});
        zebraIcon.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){zebraMenu();return true;}});
        zoomIcon=new MonitorIcon(this,MonitorIcon.ZOOM,"เต็มภาพ",new View.OnClickListener(){public void onClick(View v){zoom=zoom==1?2:zoom==2?4:1;applyDisplay();}});
        peak.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){peakingMenu();return true;}});
        insetIcon=new MonitorIcon(this,MonitorIcon.ZOOM,"กรอบ",new View.OnClickListener(){public void onClick(View v){insetMenu();}});
        LinearLayout leftActions=new LinearLayout(this);leftActions.setOrientation(LinearLayout.VERTICAL);
        for(View[] pair:new View[][]{{connect,settings},{gridIcon,insetIcon}}){LinearLayout row=new LinearLayout(this);for(View v:pair)row.addView(v,new LinearLayout.LayoutParams(0,dp(48),1));leftActions.addView(row,new LinearLayout.LayoutParams(-1,dp(48)));}left.addView(leftActions,1);
        for(View v:new View[]{peak,zebraIcon,zoomIcon,hist})rail.addView(v,new LinearLayout.LayoutParams(-1,dp(48)));
        ScrollView toolsScroll=new ScrollView(this);toolsScroll.setBackgroundColor(0xdc000000);toolsScroll.setFillViewport(true);toolsScroll.addView(rail);screen.addView(toolsScroll);rightDrawer=toolsScroll;
        screen.addView(histogramView);
        menuButton=new MonitorIcon(this,MonitorIcon.SETTINGS,"ซ่อน",new View.OnClickListener(){public void onClick(View v){showControls(!controlsShown);}});screen.addView(menuButton);
        applyDisplay();
        screen.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){public WindowInsets onApplyWindowInsets(View v,WindowInsets insets){if(Build.VERSION.SDK_INT>=30){android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(i.left,i.top,i.right,i.bottom);}else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;}});
        setContentView(screen);
        IntentFilter filter=new IntentFilter(USB_PERMISSION);filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(receiver,filter);registered=true;main.post(ui);
    }
    private final Runnable ui=new Runnable(){public void run(){if(destroyed)return;HdmiSession s=session;long now=SystemClock.elapsedRealtime();boolean playing=s!=null&&s.eligible&&!paused&&lastPresented>0&&now-lastPresented<1500;
        if(s!=null&&s.eligible&&!playing&&lastPresented>0){s.eligible=false;surface.clear();state("ภาพสดหยุด · รอสัญญาณจาก Capture / ตรวจ HDMI");}
        if(playing&&!wasPlaying)controlsUntil=now+5000;
        android.view.accessibility.AccessibilityManager access=(android.view.accessibility.AccessibilityManager)getSystemService(ACCESSIBILITY_SERVICE);
        if(!playing&&!controlsShown)showControls(true);
        else if(playing&&controlsShown&&now>=controlsUntil&&getWindow().getDecorView().hasWindowFocus()&&(access==null||!access.isTouchExplorationEnabled()))showControls(false);
        wasPlaying=playing;
        message.setVisibility(playing?View.GONE:View.VISIBLE);message.setText(state);
        String info=s==null?"กด REC ที่กล้อง":s.width>0?"ภาพรับ\n"+s.width+"×"+s.height:"กำลังรอภาพ";
        if(showStats&&s!=null)info+="\n"+s.capture.description;
        sideInfo.setVisibility(showStats?View.VISIBLE:View.GONE);sideInfo.setText(info);profileButton.setText((autoAspect?"Auto ":"ภาพ ")+(profile==0?"A":"B")+" ⇄");
        connect.setActivated(s!=null);connect.label(retiring!=null?"รอ":wanted||connecting?"หยุด":"เริ่ม");connect.setEnabled(!paused&&retiring==null);
        if(s!=null&&now-s.statsAt>=1000){long elapsed=Math.max(1,now-s.statsAt);metrics=String.format(Locale.US,"รับ %.1f / ส่งจอ %.1f fps\nDecode %d · Draw %d\nหลังรับ→ส่งจอ %d ms",s.received.getAndSet(0)*1000.0/elapsed,s.displayed.getAndSet(0)*1000.0/elapsed,s.decode,s.draw,s.age);s.statsAt=now;}
        stats.setVisibility(showStats?View.VISIBLE:View.GONE);stats.setText(metrics);histogramView.setVisibility(scopeMode>0&&playing?View.VISIBLE:View.GONE);histogramView.data(scopeMode==2?surface.waveformData():surface.histogramData(),scopeMode==2);main.postDelayed(this,500);
    }};
    private void showControls(boolean visible){controlsShown=visible;controlsUntil=SystemClock.elapsedRealtime()+5000;screen.controls(visible);menuButton.label(visible?"ซ่อน":"เมนู");menuButton.setAlpha(visible?1f:.5f);menuButton.setContentDescription(visible?"ซ่อนเครื่องมือ · ภาพเต็มจอ":"แสดงเครื่องมือ");}
    @Override public void onUserInteraction(){super.onUserInteraction();controlsUntil=SystemClock.elapsedRealtime()+5000;}
    @Override public void onWindowFocusChanged(boolean focus){super.onWindowFocusChanged(focus);if(focus){getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN);controlsUntil=SystemClock.elapsedRealtime()+5000;}}
    private void tryConnect(){
        if(destroyed||paused||!wanted||connecting||session!=null||retiring!=null)return;
        final ArrayList<UsbDevice> devices=new ArrayList<UsbDevice>();for(UsbDevice d:usb.getDeviceList().values())if(UvcCapture.matches(d))devices.add(d);
        Collections.sort(devices,new Comparator<UsbDevice>(){public int compare(UsbDevice a,UsbDevice b){return a.getDeviceName().compareTo(b.getDeviceName());}});
        if(devices.isEmpty()){state("ยังไม่พบ HDMI Capture (UVC)\nต่อ Capture ผ่าน OTG แล้วแตะเริ่ม\nใช้สาย HDMI จากกล้องไป Capture");return;}
        connecting=true;permissionGeneration++;
        if(devices.size()==1){candidate=devices.get(0);continueConnect();return;}
        String[] names=new String[devices.size()];for(int i=0;i<names.length;i++){UsbDevice d=devices.get(i);names[i]=String.format(Locale.US,"%s · %04x:%04x · %s",d.getProductName()==null?"UVC Capture":d.getProductName(),d.getVendorId(),d.getProductId(),d.getDeviceName());}
        dialog().setTitle("เลือก HDMI Capture").setItems(names,new DialogInterface.OnClickListener(){public void onClick(DialogInterface dialog,int which){if(!wanted||destroyed)return;candidate=devices.get(which);continueConnect();}}).setOnCancelListener(new DialogInterface.OnCancelListener(){public void onCancel(DialogInterface d){wanted=false;cancelPending();state("ยกเลิกการเชื่อมต่อ");}}).show();
    }
    private void continueConnect(){
        if(destroyed||paused||!wanted||candidate==null||session!=null||retiring!=null||pendingCamera||pendingUsb)return;
        if(!usb.getDeviceList().containsKey(candidate.getDeviceName())){candidate=null;connecting=false;tryConnect();return;}
        if(!UvcCapture.matches(candidate)){wanted=false;cancelPending();state("อุปกรณ์นี้ไม่ใช่ UVC Capture");return;}
        if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){pendingCamera=true;requestPermissions(new String[]{android.Manifest.permission.CAMERA},60);return;}
        if(!usb.hasPermission(candidate)){pendingUsb=true;Intent intent=new Intent(USB_PERMISSION).setPackage(getPackageName()).putExtra("generation",permissionGeneration);try{usb.requestPermission(candidate,PendingIntent.getBroadcast(this,(int)(permissionGeneration&0x7fffffff),intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));}catch(RuntimeException e){wanted=false;cancelPending();state("ขอสิทธิ์ USB ไม่สำเร็จ · "+e.getMessage());}return;}
        UsbDevice device=candidate;candidate=null;connecting=false;
        String captureKey=device.getVendorId()+":"+device.getProductId();if(!captureKey.equals(preferences.getString("autoCaptureKey",""))){surface.aspectDetector.clear();autoAspect=false;preferences.edit().remove("autoRowsA").remove("autoRowsB").putBoolean("autoAspect",false).putString("autoCaptureKey",captureKey).apply();}
        zoom=1;applyDisplay();long token=surface.startSource();final HdmiSession s=new HdmiSession(device,token);session=s;lastPresented=0;metrics="รอเฟรมแรก";state(String.format(Locale.US,"กำลังเปิด UVC Capture %04x:%04x",device.getVendorId(),device.getProductId()));new Thread(s.capture,"HDMI-UVC").start();
    }
    private void cancelPending(){permissionGeneration++;candidate=null;connecting=false;pendingCamera=false;pendingUsb=false;}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] grants){super.onRequestPermissionsResult(request,permissions,grants);if(request!=60)return;pendingCamera=false;if(grants.length>0&&grants[0]==PackageManager.PERMISSION_GRANTED)continueConnect();else{wanted=false;cancelPending();state("ต้องอนุญาต Camera สำหรับ USB video\nอนุญาตในการตั้งค่าแอป แล้วแตะเริ่ม");}}
    private final BroadcastReceiver receiver=new BroadcastReceiver(){public void onReceive(Context c,Intent i){String action=i.getAction();
        if(USB_PERMISSION.equals(action)){if(i.getLongExtra("generation",-1)!=permissionGeneration||!pendingUsb)return;pendingUsb=false;if(candidate!=null&&usb.hasPermission(candidate))continueConnect();else{wanted=false;cancelPending();state("ไม่ได้รับสิทธิ์ USB · แตะเริ่มเพื่อลองใหม่");}}
        else if(UsbManager.ACTION_USB_DEVICE_DETACHED.equals(action)){UsbDevice d=deviceExtra(i);if(d==null)return;if(candidate!=null&&candidate.getDeviceId()==d.getDeviceId())cancelPending();HdmiSession s=session;if(s!=null&&s.capture.device.getDeviceId()==d.getDeviceId()){stopSession();state("ถอด Capture แล้ว · รอเสียบกลับ");}}
        else if(UsbManager.ACTION_USB_DEVICE_ATTACHED.equals(action)){UsbDevice d=deviceExtra(i);if(d==null||!UvcCapture.matches(d))return;if(wanted)tryConnect();else if(session==null&&!destroyed)state("พบ UVC Capture · ตั้งกล้องโหมดวิดีโอแล้วแตะเริ่ม");}
    }};
    private UsbDevice deviceExtra(Intent intent){if(Build.VERSION.SDK_INT>=33)return intent.getParcelableExtra(UsbManager.EXTRA_DEVICE,UsbDevice.class);return intent.getParcelableExtra(UsbManager.EXTRA_DEVICE);}
    private void stopSession(){HdmiSession s=session;session=null;lastPresented=0;surface.stopSource();if(s==null)return;retiring=s;s.capture.stop();}
    private final class HdmiSession implements UvcCapture.Output {
        final UvcCapture capture;final long token;final AtomicInteger received=new AtomicInteger(),displayed=new AtomicInteger();volatile boolean eligible;volatile int width,height;volatile long decode,draw,age;long statsAt=SystemClock.elapsedRealtime();
        HdmiSession(UsbDevice device,long source){token=source;capture=new UvcCapture(usb,device,lowBandwidth,this);}
        public void frame(byte[] bytes,UvcDescriptors.Mode mode){if(session!=this||paused||destroyed)return;received.incrementAndGet();surface.offerUvc(bytes,mode.encoding,mode.width,mode.height,SystemClock.elapsedRealtime(),token);}
        public void status(String text){if(session!=this||paused||destroyed)return;eligible=false;lastPresented=0;surface.clear();state(text);}
        public void finished(final String error){main.post(new Runnable(){public void run(){if(retiring==HdmiSession.this){retiring=null;if(error!=null&&!destroyed)state(error);if(!destroyed&&wanted&&!paused)tryConnect();return;}if(session!=HdmiSession.this)return;session=null;surface.stopSource();lastPresented=0;wanted=false;if(!destroyed)state(error==null?"หยุดรับภาพแล้ว":error+"\nตรวจ HDMI/Capture แล้วแตะเริ่มเพื่อลองใหม่");}});}
    }
    private void applyAspect(){HdmiSession s=session;int w=s!=null&&s.width>0?s.width:1280,h=s!=null&&s.height>0?s.height:720;screen.aspect(HdmiAspect.width(aspect,w)*100,HdmiAspect.height(aspect,h)*stretch);}
    private void applyDisplay(){
        histogram=scopeMode==1;surface.overlays(peaking,histogram);surface.filterStrongEdges(filterEdges);surface.displayOptions(peakSize,peakDensity,gridMode);surface.hdmiOptions(aspect,guardBars,stretch);surface.tools(zebra,zebraLevel,scopeMode==2,zoom);surface.insetOptions(inset,insetZoom,insetArea);surface.autoOptions(autoAspect,profile);screen.focusInset(inset);
        insetIcon.setActivated(inset);applyAppearance();gridIcon.setActivated(gridMode>0);peak.setActivated(peaking);hist.setActivated(scopeMode>0);zebraIcon.setActivated(zebra);zoomIcon.setActivated(zoom>1);zoomIcon.label(zoom==1?"เต็มภาพ":zoom+"×");
        profileAspects[profile]=aspect;profileStretch[profile]=stretch;
        preferences.edit().putBoolean("focusInset",inset).putInt("focusInsetArea",insetArea).putInt("palette",palette).putInt("panelOpacity",panelOpacity).putInt("backdrop",backdrop).putInt("focusInsetZoom",insetZoom).putBoolean("autoAspect",autoAspect).putInt("aspectA",profileAspects[0]).putInt("aspectB",profileAspects[1]).putInt("stretchA",profileStretch[0]).putInt("stretchB",profileStretch[1]).putInt("zebraLevel",zebraLevel).putInt("hdmiAspect",aspect).putBoolean("hdmiBarGuard",guardBars).putBoolean("lowBandwidth",lowBandwidth).putBoolean("stats",showStats).putInt("peakSize",peakSize).putInt("peakDensity",peakDensity).putInt("gridMode",gridMode).putBoolean("filterEdges",filterEdges).apply();applyAspect();
    }
    private void switchProfile(){autoAspect=false;profile=1-profile;aspect=profileAspects[profile];stretch=profileStretch[profile];zoom=1;applyDisplay();Toast.makeText(this,"ภาพ "+(profile==0?"A":"B")+" · สัดส่วนจอเท่านั้น ไม่สั่ง REC",Toast.LENGTH_SHORT).show();}
    private void choice(String title,String[] labels,int selected,final int type){dialog().setTitle(title).setSingleChoiceItems(labels,selected,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int value){if(type==1)peakSize=value+1;if(type==2)peakDensity=new int[]{5,10,20,30}[value];if(type==3)gridMode=value;if(type==4){autoAspect=false;aspect=HdmiAspect.choice(value);stretch=100;zoom=1;}if(type==5)scopeMode=value;if(type==6)zebraLevel=new int[]{70,80,90,95,100}[value];if(type==7)insetArea=new int[]{0,5,10,20,30}[value];if(type==8)palette=value;if(type==9)panelOpacity=new int[]{0,40,65,85,100}[value];if(type==10)backdrop=value;if(type==11){insetArea=0;insetZoom=value==0?2:4;}applyDisplay();d.dismiss();}}).setNegativeButton("ปิด",null).show();}
    private void scopeMenu(){choice("กราฟความสว่าง · ภาพ HDMI ทั้งเฟรม",new String[]{"ปิด","Histogram","Waveform"},scopeMode,5);}
    private void zebraMenu(){choice("Zebra · ระดับความสว่างภาพพรีวิว",new String[]{"70%","80%","90%","95%","100%"},zebraLevel==70?0:zebraLevel==80?1:zebraLevel==90?2:zebraLevel==95?3:4,6);}
    private void peakingMenu(){dialog().setTitle("Focus Peaking").setItems(new String[]{"ขนาดจุด","ความหนาแน่น","กรองขอบใหญ่: "+(filterEdges?"เปิด":"ปิด")},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){if(n==0)choice("ขนาดจุด",new String[]{"เล็ก · 1×1","กลาง · 2×2","ใหญ่ · 3×3"},peakSize-1,1);if(n==1)choice("ความหนาแน่นเป้าหมาย",new String[]{"0.5%","1%","2%","3%"},peakDensity==5?0:peakDensity==10?1:peakDensity==20?2:3,2);if(n==2){filterEdges=!filterEdges;applyDisplay();}}}).setNegativeButton("ปิด",null).show();}
    private void restoreCalibration(){for(int p=0;p<2;p++){String key=p==0?"A":"B";try{String[] parts=preferences.getString("autoRows"+key,"").split(",");int[] rows=new int[parts.length];for(int i=0;i<parts.length;i++)rows[i]=Integer.parseInt(parts[i]);surface.aspectDetector.restore(p,rows,preferences.getInt("autoW"+key,0),preferences.getInt("autoH"+key,0));}catch(NumberFormatException ignored){}}autoAspect=preferences.getBoolean("autoAspect",false)&&surface.aspectDetector.ready();}
    private void saveCalibration(int p){int[] rows=surface.aspectDetector.template(p);if(rows==null)return;StringBuilder b=new StringBuilder();for(int i=0;i<rows.length;i++){if(i>0)b.append(',');b.append(rows[i]);}String key=p==0?"A":"B";preferences.edit().putString("autoRows"+key,b.toString()).putInt("autoW"+key,surface.aspectDetector.width(p)).putInt("autoH"+key,surface.aspectDetector.height(p)).apply();}
    private void learnProfile(final int p){if(session==null||!session.eligible){Toast.makeText(this,"ต้องมีภาพสดก่อนเรียนรู้",Toast.LENGTH_LONG).show();return;}dialog().setTitle("เรียนรู้ภาพ "+(p==0?"A ก่อน REC":"B ระหว่าง REC")).setMessage("ตั้งกล้องและสัดส่วนของโปรไฟล์นี้ให้ถูกก่อน ถือฉากสว่างนิ่ง ไม่เปลี่ยนสถานะกล้องประมาณ 3 วินาที แอปจำเฉพาะสถิติขอบมืด ไม่บันทึกภาพ หากสองแบบไม่ต่างกันชัดจะเปิดอัตโนมัติไม่ได้ ภาพมืดหรือข้อความ ML ที่เปลี่ยนอาจทำให้แยกไม่ออกหรือสลับผิดได้ นี่ไม่ใช่ตัวตรวจ REC จริง").setPositiveButton("เริ่มเรียนรู้",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){autoAspect=false;profile=p;aspect=profileAspects[p];stretch=profileStretch[p];zoom=1;applyDisplay();surface.aspectDetector.learn(p);Toast.makeText(MainActivity.this,"กำลังเก็บขอบภาพ · คงสถานะกล้องประมาณ 3 วินาที",Toast.LENGTH_LONG).show();}}).setNegativeButton("ยกเลิก",null).show();}
    private void aspectMenu(){dialog().setTitle("สัดส่วนภาพ "+(profile==0?"A":"B")).setItems(new String[]{"อัตโนมัติ (ทดลอง): "+(autoAspect?"เปิด":"ปิด"),"เรียนรู้ A · ก่อน REC","เรียนรู้ B · ระหว่าง REC","เลือกสัดส่วน · เก็บครบเฟรม","ปรับความสูงละเอียด: "+stretch+"%","คืนค่าเต็มเฟรม / ยกเลิกซูม","สลับ A/B ด้วยมือ · ปิด Auto"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){if(n==0){if(!autoAspect&&!surface.aspectDetector.ready()){Toast.makeText(MainActivity.this,"เรียนรู้ A และ B ที่มีขอบต่างกันชัดก่อน",Toast.LENGTH_LONG).show();return;}autoAspect=!autoAspect;applyDisplay();}if(n==1||n==2)learnProfile(n-1);if(n==3)choice("สัดส่วนภาพ · ไม่ครอปขอบ",HdmiAspect.LABELS,aspect,4);if(n==4)heightMenu();if(n==5){autoAspect=false;aspect=0;stretch=100;zoom=1;applyDisplay();}if(n==6)switchProfile();}}).setNegativeButton("ปิด",null).show();}
    private void insetMenu(){dialog().setTitle("กรอบขยายตรวจโฟกัส").setItems(new String[]{"กรอบ: "+(inset?"เปิด":"ปิด"),"พื้นที่ภาพในกรอบ: "+(insetArea>0?insetArea+"%":"ตามกำลังขยาย"),"ใช้กำลังขยายเดิม: "+insetZoom+"×","วิธีใช้ / เมื่อไม่มีพื้นที่"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){if(n==0)inset=!inset;if(n==1)choice("พื้นที่ของภาพหลักที่นำมาแสดงในกรอบ",new String[]{"ตามกำลังขยายเดิม","5% · แคบ","10%","20% · กว้าง","30% · กว้างมาก"},insetArea==0?0:insetArea==5?1:insetArea==10?2:insetArea==20?3:4,7);if(n==2)choice("กำลังขยายแบบเดิม",new String[]{"2×","4×"},insetZoom==2?0:1,11);if(n==3)dialog().setTitle("กรอบตรวจโฟกัส").setMessage("10% / 20% คือพื้นที่ภาพหลักที่นำมาแสดงในกรอบ ไม่ใช่ขนาดหน้าต่างกรอบ เปอร์เซ็นต์มากขึ้นเห็นบริเวณกว้างขึ้นแต่ขยายน้อยลง\n\nกรอบใช้เฉพาะขอบว่างซ้ายล่างหรือใต้ภาพหลัก ไม่ลดขนาดหรือทับภาพหลัก หากไม่มีพื้นที่จะซ่อน แตะ/ลากบนภาพหลักเพื่อเลือกจุด ใช้ปุ่มเมนูเรียกเครื่องมือ ใช้ที่ภาพหลัก 1× และไม่เพิ่มรายละเอียดต้นทาง").setPositiveButton("ปิด",null).show();applyDisplay();}}).setNegativeButton("ปิด",null).show();}
    private void appearanceMenu(){dialog().setTitle("สีสันและพื้นหลัง").setItems(new String[]{"ธีม: "+MonitorStyle.NAMES[palette],"ความทึบแผงและเมนู: "+panelOpacity+"%","สีพื้นขอบจอ"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){if(n==0)choice("ธีมสี",MonitorStyle.NAMES,palette,8);if(n==1)choice("ความทึบ · ค่าน้อยโปร่งใสมาก",new String[]{"0% · โปร่งใส","40%","65%","85%","100% · ทึบ"},panelOpacity==0?0:panelOpacity==40?1:panelOpacity==65?2:panelOpacity==85?3:4,9);if(n==2)choice("สีเฉพาะพื้นที่ว่างนอกภาพ",new String[]{"ดำ","เทาเข้ม","น้ำเงินเข้ม","เทาอมฟ้า"},backdrop,10);}}).setNegativeButton("ปิด",null).show();}
    private void applyAppearance(){MonitorStyle style=new MonitorStyle(this,palette,panelOpacity);for(MonitorIcon icon:new MonitorIcon[]{connect,settings,peak,hist,gridIcon,zebraIcon,zoomIcon,insetIcon,menuButton})icon.appearance(style.accent(),style.base(),panelOpacity);leftDrawer.setBackground(style.panel());rightDrawer.setBackground(style.panel());histogramView.setBackground(style.panel());style.button(profileButton);int color=new int[]{0xff000000,0xff15191f,0xff101d30,0xff303742}[backdrop];screen.setBackgroundColor(color);surface.backdrop(color);}
    private AlertDialog.Builder dialog(){return new SoftDialog();}
    private final class SoftDialog extends AlertDialog.Builder {
        SoftDialog(){super(new MonitorStyle(MainActivity.this,palette,panelOpacity).dialogContext());}
        @Override public AlertDialog show(){AlertDialog view=super.show();new MonitorStyle(MainActivity.this,palette,panelOpacity).dialog(view);return view;}
    }
    private void heightMenu(){LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(20),dp(8),dp(20),dp(8));final TextView label=new TextView(this);label.setText("ความสูง "+stretch+"% · ยังคงเก็บครบเฟรม");box.addView(label);final SeekBar bar=new SeekBar(this);bar.setProgressTintList(android.content.res.ColorStateList.valueOf(new MonitorStyle(this,palette,panelOpacity).accent()));bar.setThumbTintList(android.content.res.ColorStateList.valueOf(new MonitorStyle(this,palette,panelOpacity).accent()));bar.setMax(75);bar.setProgress(stretch-75);box.addView(bar);bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){public void onProgressChanged(SeekBar b,int value,boolean user){label.setText("ความสูง "+(value+75)+"% · เก็บครบเฟรม");}public void onStartTrackingTouch(SeekBar b){}public void onStopTrackingTouch(SeekBar b){}});dialog().setTitle("แก้ภาพยืด · ภาพ "+(profile==0?"A":"B")).setView(box).setPositiveButton("ใช้",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int w){autoAspect=false;stretch=75+bar.getProgress();zoom=1;applyDisplay();}}).setNegativeButton("ยกเลิก",null).show();}
    private void displayMenu(){dialog().setTitle("เครื่องมือมอนิเตอร์").setItems(new String[]{"ภาพและสัดส่วน A/B","Focus Peaking","Zebra · "+zebraLevel+"%","กราฟความสว่าง","เส้นตาราง","กรอบขยายตรวจโฟกัส","สีสันและพื้นหลัง","การเชื่อมต่อ / ตรวจปัญหา"},new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int item){if(item==0)aspectMenu();if(item==1)peakingMenu();if(item==2)zebraMenu();if(item==3)scopeMenu();if(item==4)choice("เส้นตาราง",new String[]{"ปิด","3×3","4×4"},gridMode,3);if(item==5)insetMenu();if(item==6)appearanceMenu();if(item==7)connectionMenu();}}).setNegativeButton("ปิด",null).show();}
    private void connectionMenu(){String[] labels={"ลดแบนด์วิดท์: "+(lowBandwidth?"เปิด":"ปิด"),"สถิตินักพัฒนา: "+(showStats?"เปิด":"ปิด"),"ตรวจลายแถบสี: "+(guardBars?"เปิด":"ปิด"),"คัดลอกสถานะ","วิธีใช้ / ข้อจำกัด","ใบอนุญาต"};dialog().setTitle("การเชื่อมต่อ / ตรวจปัญหา").setItems(labels,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){if(n==0){lowBandwidth=!lowBandwidth;applyDisplay();Toast.makeText(MainActivity.this,"ใช้กับการเชื่อมต่อครั้งถัดไป",Toast.LENGTH_LONG).show();}if(n==1){showStats=!showStats;applyDisplay();}if(n==2)dialog().setTitle("ตรวจแถบสีเต็มจอ").setMessage("ขึ้นหน้ารอเมื่อลายตรง รอภาพปกติ 3 เฟรม อาจตรงกับแผ่นทดสอบจริง ไม่ซ่อมสัญญาณ HDMI").setNegativeButton("ปิด",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){guardBars=false;applyDisplay();}}).setPositiveButton("เปิด",new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int n){guardBars=true;applyDisplay();}}).show();if(n==3)copyDiagnostics();if(n==4)dialog().setTitle("มอนิเตอร์ HDMI · งานวิดีโอ").setMessage("กด REC ที่กล้อง แอปไม่สั่ง REC และไม่ทราบสถานะบันทึกจริง\n\nภาพ A/B เป็นโปรไฟล์สัดส่วนจอ สลับเองหรือเรียนรู้ขอบ A/B เพื่อทดลอง Auto หาก 600D เปลี่ยนสัดส่วนตอน REC ค่าเริ่มต้น A ตามภาพรับ / B 4:3 ทุกสัดส่วนเก็บครบเฟรม เมื่อซูม 2×/4× จะเห็นเฉพาะส่วนที่เลือก แตะปุ่มซูมกลับเต็มภาพได้\n\nถ้าบน/ล่างหายจากสัญญาณที่กล้องส่งมา แอปนำกลับไม่ได้ ไม่เดา REC เพื่อสลับโปรไฟล์\n\nZebra และกราฟคำนวณจากภาพ HDMI ทั้งเฟรม รวมข้อความ ML ไม่ใช่ RAW หรือระดับแสงเซนเซอร์ ซูมไม่เปลี่ยนพื้นที่วิเคราะห์กราฟ\n\nตรวจ REC ที่กล้องก่อนต่อสาย แล้วลอง 3 รอบก่อน/ระหว่าง/หลังรับภาพ หากใช้ ML ใช้ Force HDMI-VGA = OFF เป็นฐาน\n\nยังไม่มีการยืนยันผลทดสอบ 600D/Capture/Android จริงโดยผู้พัฒนา").setPositiveButton("ปิด",null).show();if(n==5)notices();}}).setNegativeButton("ปิด",null).show();}
    private void notices(){try{InputStream in=getResources().openRawResource(R.raw.native_notices);ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);in.close();TextView text=new TextView(this);text.setText(new String(out.toByteArray(),"UTF-8"));text.setTextSize(11);ScrollView view=new ScrollView(this);view.addView(text);dialog().setTitle("Native runtime notices").setView(view).setPositiveButton("ปิด",null).show();}catch(IOException e){state(e.getMessage());}}
    private void copyDiagnostics(){StringBuilder b=new StringBuilder("HDMI Video Monitor 0.13.0\nAndroid "+Build.VERSION.RELEASE+" / "+Build.MANUFACTURER+" "+Build.MODEL+"\n");b.append(metrics).append("\naspect=").append(aspect).append(" profile=").append(profile).append(" stretch=").append(stretch).append(" zoom=").append(zoom).append(" zebra=").append(zebra).append(" zebraLevel=").append(zebraLevel).append(" scope=").append(scopeMode).append(" autoAspect=").append(autoAspect).append(" insetAreaPercent=").append(insetArea).append(" theme=").append(palette).append(" panelOpacity=").append(panelOpacity).append(" focusInset=").append(inset).append(" insetVisible=").append(surface.insetVisible()).append(" guard=").append(guardBars).append(" lowBandwidth=").append(lowBandwidth).append('\n');HdmiSession s=session;if(s!=null)b.append(String.format(Locale.US,"UVC %04x:%04x ",s.capture.device.getVendorId(),s.capture.device.getProductId())).append(s.capture.description).append(" actual=").append(s.width).append('x').append(s.height).append('\n');synchronized(this){for(String line:diagnostics)b.append(line).append('\n');}((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("HDMI diagnostics",b.toString()));Toast.makeText(this,"คัดลอกสถานะแล้ว",Toast.LENGTH_SHORT).show();}
    @Override protected void onPause(){paused=true;stopSession();super.onPause();}
    @Override protected void onResume(){super.onResume();paused=false;if(wanted){if(connecting)continueConnect();else tryConnect();}}
    @Override protected void onDestroy(){destroyed=true;wanted=false;cancelPending();main.removeCallbacksAndMessages(null);if(registered)unregisterReceiver(receiver);stopSession();surface.close();super.onDestroy();}
}
