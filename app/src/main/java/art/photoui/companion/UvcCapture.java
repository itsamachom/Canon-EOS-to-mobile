package art.photoui.companion;
import android.hardware.usb.*;import android.os.SystemClock;import java.io.IOException;import java.util.*;
/** One capture session; Android USB grant + native USBFS, no camera-vendor protocol. */
public final class UvcCapture implements Runnable,UvcNative.Sink {
    public interface Output {void frame(byte[] data,UvcDescriptors.Mode mode);void status(String text);void finished(String error);}
    public final UsbDevice device;private final UsbManager manager;private final Output output;private final boolean lowBandwidth;
    private volatile boolean stopped;private UsbDeviceConnection connection;private UsbInterface control,stream,active;private long handle;private boolean controlClaimed,streamClaimed;private long runFrames,firstFrameAt,lastFrameAt;private UvcDescriptors.Mode mode;
    public volatile String description="UVC";public volatile long frameAt;
    public UvcCapture(UsbManager m,UsbDevice d,boolean low,Output o){manager=m;device=d;lowBandwidth=low;output=o;}
    public static boolean matches(UsbDevice d){for(int i=0;i<d.getInterfaceCount();i++){UsbInterface f=d.getInterface(i);if(f.getInterfaceClass()==14&&f.getInterfaceSubclass()==2)return true;}return false;}
    private UsbInterface iface(int id,int alt)throws IOException{for(int i=0;i<device.getInterfaceCount();i++){UsbInterface f=device.getInterface(i);if(f.getId()==id&&f.getAlternateSetting()==alt)return f;}throw new IOException("UVC interface/alternate not exposed by Android");}
    private int transfer(boolean input,int request,int selector,int index,byte[] data)throws IOException{if(stopped)throw new IOException("UVC stopped");UvcControls.check(input,request,selector,index,data.length);return connection.controlTransfer(input?0xa1:0x21,request,selector<<8,index,data,data.length,1000);}
    public void run(){String failure=null;try{
        connection=manager.openDevice(device);if(connection==null)throw new IOException("เปิด UVC ไม่ได้ ตรวจสิทธิ์ USB/Camera");
        UvcDescriptors d=UvcDescriptors.parse(connection.getRawDescriptors());output.status("UVC · พบ "+d.modes.size()+" โหมดภาพ กำลังเจรจา Capture");control=iface(d.control,0);if(!connection.claimInterface(control,true))throw new IOException("UVC control ถูกใช้งานโดยแอปอื่น");controlClaimed=true;
        List<UvcDescriptors.Mode> modes=d.ranked(lowBandwidth);IOException last=null;UvcNegotiation.Result result=null;
        for(UvcDescriptors.Mode selected:modes){if(stopped)break;try{stream=iface(selected.iface,0);if(!connection.claimInterface(stream,true))throw new IOException("UVC stream ถูกใช้งานอยู่");streamClaimed=true;if(!connection.setInterface(stream))throw new IOException("ตั้ง UVC alternate 0 ไม่สำเร็จ");
            result=UvcNegotiation.start(new UvcNegotiation.Port(){public int control(boolean in,int req,int selector,int index,byte[] bytes)throws IOException{return transfer(in,req,selector,index,bytes);}},d,selected);mode=selected;break;
        }catch(IOException e){last=e;if(streamClaimed)connection.releaseInterface(stream);streamClaimed=false;stream=null;}}
        if(stopped)return;if(result==null||mode==null)throw last==null?new IOException("ไม่มีโหมด UVC ที่เจรจาได้"):last;
        UvcDescriptors.Endpoint endpoint=d.endpoint(mode,result.payload);active=iface(endpoint.iface,endpoint.alternate);
        UvcRecovery recovery=new UvcRecovery();while(!stopped){
            if(!connection.setInterface(active))throw new IOException("เปิด UVC alternate ไม่สำเร็จ");
            description=(mode.encoding==0?"MJPEG ":"YUY2 ")+mode.width+"×"+mode.height+" · "+String.format(Locale.US,"%.1f",10000000.0/result.interval)+" fps ที่ Capture ยอมรับ";
            output.status("HDMI Capture · รอภาพจาก HDMI\n"+description);
            runFrames=0;firstFrameAt=lastFrameAt=0;
            synchronized(this){if(stopped)return;handle=UvcNative.create(connection.getFileDescriptor());}
            int outcome;
            try{outcome=UvcNative.run(handle,endpoint.address,endpoint.kind,endpoint.capacity,result.payload,Math.max(result.frameBytes,mode.maxFrame),mode.encoding,mode.width*mode.height*2,this);}
            finally{synchronized(this){if(handle!=0){UvcNative.destroy(handle);handle=0;}}}
            if(stopped||outcome==0)break;if(!recovery.restart(runFrames,lastFrameAt-firstFrameAt))throw new IOException("UVC ไม่ส่งเฟรมครบ ตรวจ HDMI/โหมดกล้อง แล้วแตะเริ่มเพื่อลองใหม่");output.status("ไม่มีเฟรมครบ · เริ่ม Capture ใหม่ ("+recovery.stalls()+"/2)");
            connection.setInterface(stream);Thread.sleep(300);
            // Reassert negotiated COMMIT after a stalled USB stream; camera HDMI mode is untouched.
            if(transfer(false,1,2,mode.iface,result.commit)!=result.commit.length)throw new IOException("UVC restart COMMIT failed");
        }
    }catch(LinkageError e){failure="ไม่พบตัวรับ UVC สำหรับ CPU เครื่องนี้";}
    catch(Exception e){if(!stopped)failure=e.getMessage();}
    finally{
        stopped=true;synchronized(this){if(handle!=0){UvcNative.destroy(handle);handle=0;}}
        if(connection!=null){
            try{if(streamClaimed&&stream!=null)connection.setInterface(stream);}catch(RuntimeException e){if(failure==null)failure="UVC alternate cleanup: "+e.getMessage();}
            try{if(streamClaimed&&stream!=null)connection.releaseInterface(stream);}catch(RuntimeException e){if(failure==null)failure="UVC stream cleanup: "+e.getMessage();}
            try{if(controlClaimed&&control!=null)connection.releaseInterface(control);}catch(RuntimeException e){if(failure==null)failure="UVC control cleanup: "+e.getMessage();}
            try{connection.close();}catch(RuntimeException e){if(failure==null)failure="UVC close: "+e.getMessage();}
        }
        output.finished(failure);
    }}
    public void frame(byte[] bytes){if(stopped)return;frameAt=SystemClock.elapsedRealtime();if(runFrames++==0)firstFrameAt=frameAt;lastFrameAt=frameAt;output.frame(bytes,mode);}
    public synchronized void stop(){stopped=true;if(handle!=0)UvcNative.stop(handle);}
}
