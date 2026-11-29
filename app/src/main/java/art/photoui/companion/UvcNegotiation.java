package art.photoui.companion;
import java.io.IOException;import java.util.Arrays;
/** Standard class-specific VS PROBE/COMMIT only. Never sends a Canon camera command. */
public final class UvcNegotiation {
    public interface Port {int control(boolean input,int request,int selector,int iface,byte[] data)throws IOException;}
    public static final class Result {public final byte[] commit;public final int payload,frameBytes,interval;Result(byte[] b,int p,int f,int t){commit=b;payload=p;frameBytes=f;interval=t;}}
    public static Result start(Port port,UvcDescriptors descriptors,UvcDescriptors.Mode mode)throws IOException{
        byte[] length=new byte[2];int count=port.control(true,0x85,1,mode.iface,length);int len=count==2?UsbBytes.u16(length,0):descriptors.version>=0x150?48:descriptors.version>=0x110?34:26;
        if(len!=26&&len!=34&&len!=48)throw new IOException("Unsupported UVC probe length "+len);
        byte[] b=new byte[len];UsbBytes.put(b,0,1,2);b[2]=(byte)mode.format;b[3]=(byte)mode.frame;UsbBytes.put(b,4,mode.interval,4);UsbBytes.put(b,18,mode.maxFrame,4);
        if(port.control(false,1,1,mode.iface,b)!=len)throw new IOException("UVC SET PROBE failed");
        count=port.control(true,0x81,1,mode.iface,b);if((count!=26&&count!=34&&count!=48)||count>len)throw new IOException("UVC GET PROBE failed");b=Arrays.copyOf(b,count);
        long frame=UsbBytes.u32(b,18),payload=UsbBytes.u32(b,22),interval=UsbBytes.u32(b,4);
        if((b[2]&255)!=mode.format||(b[3]&255)!=mode.frame||frame<1||frame>UvcDescriptors.MAX_FRAME||payload<1||payload>1024*1024||interval<1||interval>Integer.MAX_VALUE)throw new IOException("Capture returned invalid/different PROBE");
        if(mode.encoding==UvcDescriptors.YUY2&&frame!=mode.width*mode.height*2)throw new IOException("UVC YUY2 size mismatch");
        descriptors.endpoint(mode,payload);
        if(port.control(false,1,2,mode.iface,b)!=b.length)throw new IOException("UVC COMMIT failed");return new Result(b,(int)payload,(int)frame,(int)interval);
    }
}
