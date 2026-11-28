package art.photoui.companion;
import java.io.*;

/** All reported camera modes; safe mode transitions with no camera mode/shutter writes. */
public final class PreviewMonitor {
    public interface Output {void frame(byte[] jpeg,long receivedAt,long usbMs);void clear(String text);void status(boolean recording);}
    private final EosCamera camera;private final EosCamera.Clock clock;private final Output output;
    public static final class ReturnCamera extends IOException{private static final long serialVersionUID=1L;public ReturnCamera(){super("ถ่ายภาพแล้ว · คืนการควบคุมให้กล้องเพื่อปรับค่า/กดดูภาพ แตะมอนิเตอร์เมื่อต้องการรับภาพอีกครั้ง");}}
    private long objectBaseline;
    private Long previousMode;
    private long lastPoll=-1,lastKeep=-1,retryAfter,lastFrame=-1,lastStaleMessage=-1;
    public volatile boolean cardReadout=true;
    private boolean streaming,formatWaiting,closed,waitingShown;
    public PreviewMonitor(EosCamera c,EosCamera.Clock k,Output o){camera=c;clock=k;output=o;}
    public long step()throws IOException{
        if(closed)return 500;
        long now=clock.now();
        if(lastPoll<0||now-lastPoll>=200){camera.poll();lastPoll=clock.now();}
        if(!camera.previewMode()){
            if(!waitingShown){output.clear("รออ่านโหมดกล้อง");waitingShown=true;}
            formatWaiting=false;retryAfter=0;lastFrame=-1;
            if(camera.live||camera.changedOutput||camera.changedMode)camera.stopLive();
            previousMode=null;streaming=false;return 200;
        }
        Long mode=camera.properties.get(0xd105);
        if(previousMode==null||!previousMode.equals(mode)){
            output.clear(CameraModes.label(mode)+" · กำลังรับ Live View");
            if(camera.live||camera.changedOutput||camera.changedMode)camera.stopLive();
            objectBaseline=camera.stillObjects;previousMode=mode;retryAfter=0;formatWaiting=false;streaming=false;lastFrame=-1;waitingShown=false;
        }
        if(CameraModes.still(camera.properties.get(0xd105))&&!camera.recording()&&camera.stillObjects>objectBaseline)throw new ReturnCamera();
        camera.refreshReadout(clock.now(),cardReadout);
        if(CameraModes.still(camera.properties.get(0xd105))&&!camera.recording()&&camera.stillObjects>objectBaseline)throw new ReturnCamera();
        output.status(camera.recording());
        if(now<retryAfter)return 200;
        if(!camera.live){
            try{camera.startLive();streaming=camera.live;lastFrame=clock.now();}
            catch(EosCamera.Notice e){output.clear(e.getMessage());retryAfter=clock.now()+2000;return 200;}
            catch(Ptp.Rejected e){if(e.code!=0x2019)throw e;output.clear(e.getMessage());retryAfter=clock.now()+2000;return 200;}
        }
        // A mode event may arrive in startLive's property reads.
        if(!camera.previewMode()||!mode.equals(camera.properties.get(0xd105))){output.clear("โหมดกล้องเปลี่ยน · รอ Live View ใหม่");previousMode=null;camera.stopLive();streaming=false;return 200;}
        now=clock.now();if(lastKeep<0||now-lastKeep>=10000){if(camera.operations.contains(0x911d))camera.call(0x911d);lastKeep=now;}
        long started=clock.now();byte[] jpeg;
        try{jpeg=camera.frame();}
        catch(EosCamera.Notice e){
            if(!formatWaiting){output.clear(e.getMessage()+" · รอรูปแบบภาพที่รองรับ");formatWaiting=true;}
            // Keep the existing EVF/USB session; do not write output/REC while recovering format changes.
            retryAfter=clock.now()+1000;return 200;
        }
        now=clock.now();
        if(jpeg==null){
            if(lastFrame>=0&&now-lastFrame>=1500&&(lastStaleMessage<0||now-lastStaleMessage>=1500)){output.clear("ภาพค้าง · กล้องยังไม่ส่งภาพใหม่");lastStaleMessage=now;}
            return 30;
        }
        if(jpeg.length>2*1024*1024)throw new IOException("เฟรม Live View ใหญ่เกิน 2 MiB");
        formatWaiting=false;lastFrame=now;lastStaleMessage=-1;output.frame(jpeg,now,now-started);return 0;
    }
    public boolean streaming(){return streaming&&!closed&&!formatWaiting;}
    public void close()throws IOException{if(closed)return;closed=true;streaming=false;output.clear("หยุดรับภาพแล้ว");camera.stopLive();}
    public static long delay(long workMs,long requested){
        // Preserve the user's fixed 12 fps budget; account for USB/event work, no extra post-frame delay.
        return requested>0?requested:Math.max(1,84-Math.max(0,workMs));
    }
}
