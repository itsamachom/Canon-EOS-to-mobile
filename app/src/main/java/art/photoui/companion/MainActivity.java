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
    private MonitorIcon connect,peak,hist,gridIcon;
    private TextView message,sideInfo,stats;
    private MonitorHistogram histogramView;
    private boolean peaking,histogram,showStats,lowBandwidth,guardBars,filterEdges=true;
    private int aspect,peakSize=2,peakDensity=5,gridMode;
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
        peakSize=Math.max(1,Math.min(3,preferences.getInt("peakSize",2)));peakDensity=preferences.getInt("peakDensity",5);
        filterEdges=preferences.getBoolean("filterEdges",true);gridMode=Math.max(0,Math.min(2,preferences.getInt("gridMode",0)));
        if(!preferences.getBoolean("hdmiVideoOnlyV1",false)){aspect=0;guardBars=false;lowBandwidth=false;showStats=false;preferences.edit().putBoolean("hdmiVideoOnlyV1",true).apply();}
        usb=(UsbManager)getSystemService(USB_SERVICE);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON|WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|View.SYSTEM_UI_FLAG_FULLSCREEN);
        screen=new MonitorScreen(this);screen.setBackgroundColor(Color.BLACK);
        surface=new VideoSurface(this,new VideoSurface.Listener(){
            public void presented(long source,long decode,long draw,long age){HdmiSession s=session;if(s==null||s.token!=source||paused||destroyed)return;s.eligible=true;lastPresented=SystemClock.elapsedRealtime();s.displayed.incrementAndGet();s.decode=decode;s.draw=draw;s.age=age;}
            public void dimensions(long source,final int w,final int h){final HdmiSession s=session;if(s==null||s.token!=source||paused||destroyed)return;s.width=w;s.height=h;main.post(new Runnable(){public void run(){if(session==s&&!destroyed)applyAspect();}});}
            public void failed(long source,String text){HdmiSession s=session;if(s!=null&&s.token==source&&!paused&&!destroyed){s.eligible=false;state(text);}}
        });screen.addView(surface);
        message=new TextView(this);message.setTextColor(0xffdae6ec);message.setTextSize(17);message.setGravity(Gravity.CENTER);message.setPadding(dp(16),dp(12),dp(16),dp(12));screen.addView(message);
        LinearLayout left=new LinearLayout(this);left.setOrientation(LinearLayout.VERTICAL);left.setPadding(dp(6),dp(8),dp(4),dp(6));
        TextView title=new TextView(this);title.setText("HDMI");title.setTextSize(17);title.setTextColor(Color.WHITE);title.setGravity(Gravity.CENTER);left.addView(title);
        sideInfo=new TextView(this);sideInfo.setTextSize(10);sideInfo.setTextColor(0xffadc2cd);sideInfo.setPadding(0,dp(8),0,dp(8));left.addView(sideInfo);
        histogramView=new MonitorHistogram(this);left.addView(histogramView,new LinearLayout.LayoutParams(-1,dp(62)));
        stats=new TextView(this);stats.setTextSize(9);stats.setTextColor(0xff8fa7b3);stats.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){copyDiagnostics();return true;}});left.addView(stats);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.addView(left);screen.addView(scroll);
        LinearLayout rail=new LinearLayout(this);rail.setOrientation(LinearLayout.VERTICAL);rail.setPadding(dp(4),dp(10),dp(4),dp(10));
        connect=new MonitorIcon(this,MonitorIcon.POWER,"เริ่ม",new View.OnClickListener(){public void onClick(View v){if(wanted||session!=null||connecting){wanted=false;cancelPending();stopSession();state("หยุดรับภาพแล้ว · แตะเริ่มเพื่อเชื่อมต่อ Capture");}else{wanted=true;tryConnect();}}});
        MonitorIcon settings=new MonitorIcon(this,MonitorIcon.SETTINGS,"แสดงผล",new View.OnClickListener(){public void onClick(View v){displayMenu();}});
        peak=new MonitorIcon(this,MonitorIcon.PEAKING,"Peaking",new View.OnClickListener(){public void onClick(View v){peaking=!peaking;peak.setActivated(peaking);surface.overlays(peaking,histogram);}});
        hist=new MonitorIcon(this,MonitorIcon.HISTOGRAM,"Histogram",new View.OnClickListener(){public void onClick(View v){histogram=!histogram;hist.setActivated(histogram);surface.overlays(peaking,histogram);}});
        gridIcon=new MonitorIcon(this,MonitorIcon.GRID,"ตาราง",new View.OnClickListener(){public void onClick(View v){choice("เส้นตาราง",new String[]{"ปิด","3×3","4×4"},gridMode,3);}});
        gridIcon.setOnLongClickListener(new View.OnLongClickListener(){public boolean onLongClick(View v){aspectMenu();return true;}});
        for(View v:new View[]{connect,settings,peak,hist,gridIcon})rail.addView(v,new LinearLayout.LayoutParams(-1,0,1));screen.addView(rail);
        applyDisplay();
        screen.setOnApplyWindowInsetsListener(new View.OnApplyWindowInsetsListener(){public WindowInsets onApplyWindowInsets(View v,WindowInsets insets){if(Build.VERSION.SDK_INT>=30){android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());v.setPadding(i.left,i.top,i.right,i.bottom);}else v.setPadding(insets.getSystemWindowInsetLeft(),insets.getSystemWindowInsetTop(),insets.getSystemWindowInsetRight(),insets.getSystemWindowInsetBottom());return insets;}});
        setContentView(screen);
        IntentFilter filter=new IntentFilter(USB_PERMISSION);filter.addAction(UsbManager.ACTION_USB_DEVICE_ATTACHED);filter.addAction(UsbManager.ACTION_USB_DEVICE_DETACHED);
        if(Build.VERSION.SDK_INT>=33)registerReceiver(receiver,filter,Context.RECEIVER_NOT_EXPORTED);else registerReceiver(receiver,filter);registered=true;main.post(ui);
    }
    private final Runnable ui=new Runnable(){public void run(){if(destroyed)return;HdmiSession s=session;long now=SystemClock.elapsedRealtime();boolean playing=s!=null&&s.eligible&&!paused&&lastPresented>0&&now-lastPresented<1500;
        if(s!=null&&s.eligible&&!playing&&lastPresented>0){s.eligible=false;surface.clear();state("ภาพสดหยุด · รอสัญญาณจาก Capture / ตรวจ HDMI");}
        message.setVisibility(playing?View.GONE:View.VISIBLE);message.setText(state);
        String info=s==null?"มอนิเตอร์วิดีโอ\nกด REC ที่กล้อง":s.capture.description+(s.width>0?"\nภาพรับ "+s.width+"×"+s.height:"");if(aspect>0)info+="\nแสดง "+new String[]{"","4:3","16:9","3:2"}[aspect];sideInfo.setText(info);
        connect.setActivated(s!=null);connect.label(retiring!=null?"กำลังหยุด":wanted||connecting?"หยุด":"เริ่ม");connect.setEnabled(!paused&&retiring==null);
        if(s!=null&&now-s.statsAt>=1000){long elapsed=Math.max(1,now-s.statsAt);metrics=String.format(Locale.US,"รับ %.1f / ส่งจอ %.1f fps\nDecode %d · Draw %d\nหลังรับ→ส่งจอ %d ms",s.received.getAndSet(0)*1000.0/elapsed,s.displayed.getAndSet(0)*1000.0/elapsed,s.decode,s.draw,s.age);s.statsAt=now;}
        stats.setVisibility(showStats?View.VISIBLE:View.GONE);stats.setText(metrics);histogramView.setVisibility(histogram&&playing?View.VISIBLE:View.GONE);histogramView.data(surface.histogramData());main.postDelayed(this,500);
    }};
    private void tryConnect(){
        if(destroyed||paused||!wanted||connecting||session!=null||retiring!=null)return;
        final ArrayList<UsbDevice> devices=new ArrayList<UsbDevice>();for(UsbDevice d:usb.getDeviceList().values())if(UvcCapture.matches(d))devices.add(d);
        Collections.sort(devices,new Comparator<UsbDevice>(){public int compare(UsbDevice a,UsbDevice b){return a.getDeviceName().compareTo(b.getDeviceName());}});
        if(devices.isEmpty()){state("ยังไม่พบ HDMI Capture (UVC)\nต่อ Capture ผ่าน OTG แล้วแตะเริ่ม\nใช้สาย HDMI จากกล้องไป Capture");return;}
        connecting=true;permissionGeneration++;
        if(devices.size()==1){candidate=devices.get(0);continueConnect();return;}
        String[] names=new String[devices.size()];for(int i=0;i<names.length;i++){UsbDevice d=devices.get(i);names[i]=String.format(Locale.US,"%s · %04x:%04x · %s",d.getProductName()==null?"UVC Capture":d.getProductName(),d.getVendorId(),d.getProductId(),d.getDeviceName());}
        new AlertDialog.Builder(this).setTitle("เลือก HDMI Capture").setItems(names,new DialogInterface.OnClickListener(){public void onClick(DialogInterface dialog,int which){if(!wanted||destroyed)return;candidate=devices.get(which);continueConnect();}}).setOnCancelListener(new DialogInterface.OnCancelListener(){public void onCancel(DialogInterface d){wanted=false;cancelPending();state("ยกเลิกการเชื่อมต่อ");}}).show();
    }
    private void continueConnect(){
        if(destroyed||paused||!wanted||candidate==null||session!=null||retiring!=null||pendingCamera||pendingUsb)return;
        if(!usb.getDeviceList().containsKey(candidate.getDeviceName())){candidate=null;connecting=false;tryConnect();return;}
        if(!UvcCapture.matches(candidate)){wanted=false;cancelPending();state("อุปกรณ์นี้ไม่ใช่ UVC Capture");return;}
        if(checkSelfPermission(android.Manifest.permission.CAMERA)!=PackageManager.PERMISSION_GRANTED){pendingCamera=true;requestPermissions(new String[]{android.Manifest.permission.CAMERA},60);return;}
        if(!usb.hasPermission(candidate)){pendingUsb=true;Intent intent=new Intent(USB_PERMISSION).setPackage(getPackageName()).putExtra("generation",permissionGeneration);try{usb.requestPermission(candidate,PendingIntent.getBroadcast(this,(int)(permissionGeneration&0x7fffffff),intent,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));}catch(RuntimeException e){wanted=false;cancelPending();state("ขอสิทธิ์ USB ไม่สำเร็จ · "+e.getMessage());}return;}
        UsbDevice device=candidate;candidate=null;connecting=false;long token=surface.startSource();final HdmiSession s=new HdmiSession(device,token);session=s;lastPresented=0;metrics="รอเฟรมแรก";state(String.format(Locale.US,"กำลังเปิด UVC Capture %04x:%04x",device.getVendorId(),device.getProductId()));new Thread(s.capture,"HDMI-UVC").start();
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
    private void applyAspect(){HdmiSession s=session;int w=s!=null&&s.width>0?s.width:1280,h=s!=null&&s.height>0?s.height:720;screen.aspect(HdmiAspect.width(aspect,w),HdmiAspect.height(aspect,h));}
    private void applyDisplay(){surface.filterStrongEdges(filterEdges);surface.displayOptions(peakSize,peakDensity,gridMode);surface.hdmiOptions(aspect,guardBars);gridIcon.setActivated(gridMode>0);preferences.edit().putInt("hdmiAspect",aspect).putBoolean("hdmiBarGuard",guardBars).putBoolean("lowBandwidth",lowBandwidth).putBoolean("stats",showStats).putInt("peakSize",peakSize).putInt("peakDensity",peakDensity).putInt("gridMode",gridMode).putBoolean("filterEdges",filterEdges).apply();applyAspect();}
    private void choice(String title,String[] labels,int selected,final int type){new AlertDialog.Builder(this).setTitle(title).setSingleChoiceItems(labels,selected,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int value){if(type==1)peakSize=value+1;if(type==2)peakDensity=new int[]{5,10,20,30}[value];if(type==3)gridMode=value;if(type==4)aspect=HdmiAspect.choice(value);applyDisplay();d.dismiss();}}).setNegativeButton("ยกเลิก",null).show();}
    private void aspectMenu(){choice("สัดส่วนมอนิเตอร์",HdmiAspect.LABELS,aspect,4);}
    private void displayMenu(){String[] labels={"สัดส่วนภาพ","ขนาด Peaking","ความหนาแน่น Peaking","กรองขอบใหญ่: "+(filterEdges?"เปิด":"ปิด"),"ตาราง","ลดแบนด์วิดท์: "+(lowBandwidth?"เปิด":"ปิด"),"สถิติรับ/ส่งจอ: "+(showStats?"เปิด":"ปิด"),"ตรวจลายแถบสี: "+(guardBars?"เปิด":"ปิด"),"คัดลอกสถานะ","วิธีทดลองวิดีโอ / ขอบเขต","ใบอนุญาต native"};new AlertDialog.Builder(this).setTitle("HDMI Video Monitor").setItems(labels,new DialogInterface.OnClickListener(){public void onClick(DialogInterface d,int item){
        if(item==0)aspectMenu();if(item==1)choice("ขนาด Peaking",new String[]{"1×1","2×2","3×3"},peakSize-1,1);if(item==2)choice("จุดรายละเอียดเป้าหมาย",new String[]{"0.5%","1%","2%","3%"},peakDensity==5?0:peakDensity==10?1:peakDensity==20?2:3,2);
        if(item==3){filterEdges=!filterEdges;applyDisplay();}if(item==4)choice("ตาราง",new String[]{"ปิด","3×3","4×4"},gridMode,3);
        if(item==5){lowBandwidth=!lowBandwidth;applyDisplay();Toast.makeText(MainActivity.this,"ใช้กับการเชื่อมต่อครั้งถัดไป",Toast.LENGTH_LONG).show();}
        if(item==6){showStats=!showStats;applyDisplay();}if(item==7)new AlertDialog.Builder(MainActivity.this).setTitle("ตรวจลายแถบสี").setMessage("กรองเฉพาะลายแถบสีเต็มจอที่ตรง แล้วขึ้นหน้ารอจนมีภาพปกติ 3 เฟรม ภาพแผ่นทดสอบจริงอาจตรงด้วย ตัวเลือกนี้ไม่ซ่อมสัญญาณ HDMI").setNegativeButton("ปิด",new DialogInterface.OnClickListener(){public void onClick(DialogInterface b,int w){guardBars=false;applyDisplay();}}).setPositiveButton("เปิด",new DialogInterface.OnClickListener(){public void onClick(DialogInterface b,int w){guardBars=true;applyDisplay();}}).show();
        if(item==8)copyDiagnostics();if(item==9)new AlertDialog.Builder(MainActivity.this).setTitle("ทดสอบมอนิเตอร์วิดีโอ").setMessage("1. ถอดสายจากกล้องและตรวจว่า REC ที่กล้องทำงานก่อน\n2. ถ้าใช้ ML ให้ Force HDMI-VGA = OFF เป็นฐาน\n3. ต่อกล้อง → HDMI Capture → OTG โดยไม่เสียบ USB กล้องตรง\n4. ตั้งกล้องเป็นวิดีโอ แตะเริ่ม แล้วกด REC ที่กล้อง\n5. ลองเริ่ม/หยุด 3 รอบ ตรวจภาพกลับและเปิดดูไฟล์ที่กล้องบันทึก\n\nแอปอ่าน UVC video เท่านั้น ไม่ตรวจโหมดกล้องหรือสถานะ REC จริง หากกล้องกด REC ไม่ได้ตั้งแต่ยังไม่เปิดแอป ต้องตรวจกล้อง/ML/Capture ต่อ ไม่ถือว่าแก้แล้ว\n\nถ้าภาพยืด กดค้างตารางเพื่อแก้สัดส่วน ขนาด/เฟรมเรต Capture ไม่ใช่คุณภาพ HDMI input หรือค่าบันทึกของกล้อง ไม่มีงานภาพนิ่งหรือเสียง/วิดีโอบันทึกในมือถือ").setPositiveButton("ปิด",null).show();if(item==10)notices();
    }}).show();}
    private void notices(){try{InputStream in=getResources().openRawResource(R.raw.native_notices);ByteArrayOutputStream out=new ByteArrayOutputStream();byte[] b=new byte[4096];int n;while((n=in.read(b))!=-1)out.write(b,0,n);in.close();TextView text=new TextView(this);text.setText(new String(out.toByteArray(),"UTF-8"));text.setTextSize(11);ScrollView view=new ScrollView(this);view.addView(text);new AlertDialog.Builder(this).setTitle("Native runtime notices").setView(view).setPositiveButton("ปิด",null).show();}catch(IOException e){state(e.getMessage());}}
    private void copyDiagnostics(){StringBuilder b=new StringBuilder("HDMI Video Monitor 0.10.0\nAndroid "+Build.VERSION.RELEASE+" / "+Build.MANUFACTURER+" "+Build.MODEL+"\n");b.append(metrics).append("\naspect=").append(aspect).append(" guard=").append(guardBars).append(" lowBandwidth=").append(lowBandwidth).append('\n');HdmiSession s=session;if(s!=null)b.append(String.format(Locale.US,"UVC %04x:%04x ",s.capture.device.getVendorId(),s.capture.device.getProductId())).append(s.capture.description).append(" actual=").append(s.width).append('x').append(s.height).append('\n');synchronized(this){for(String line:diagnostics)b.append(line).append('\n');}((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("HDMI diagnostics",b.toString()));Toast.makeText(this,"คัดลอกสถานะแล้ว",Toast.LENGTH_SHORT).show();}
    @Override protected void onPause(){paused=true;stopSession();super.onPause();}
    @Override protected void onResume(){super.onResume();paused=false;if(wanted){if(connecting)continueConnect();else tryConnect();}}
    @Override protected void onDestroy(){destroyed=true;wanted=false;cancelPending();main.removeCallbacksAndMessages(null);if(registered)unregisterReceiver(receiver);stopSession();surface.close();super.onDestroy();}
}
