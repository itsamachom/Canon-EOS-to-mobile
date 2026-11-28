package art.photoui.companion;
import java.io.IOException;
/** USBFS async bulk/iso transfers use Android-granted USB fd; no root or device-path access. */
public final class UvcNative {
    static{System.loadLibrary("uvc_transport");}
    public interface Sink {void frame(byte[] data);}
    public static native long create(int fd)throws IOException;
    public static native int run(long handle,int endpoint,int kind,int packet,int payload,int maxFrame,int encoding,int expected,Sink sink)throws IOException;
    public static native void stop(long handle);
    public static native void destroy(long handle);
}
