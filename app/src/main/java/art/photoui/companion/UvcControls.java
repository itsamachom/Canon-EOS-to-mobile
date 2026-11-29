package art.photoui.companion;
import java.io.IOException;
/** Only the standard VideoStreaming PROBE/COMMIT controls used by this monitor are permitted. */
public final class UvcControls {
    public static void check(boolean input,int request,int selector,int iface,int length)throws IOException{
        boolean getLength=input&&request==0x85&&selector==1&&length==2;
        boolean probe=input&&request==0x81&&selector==1&&(length==26||length==34||length==48);
        boolean set=!input&&request==1&&(selector==1||selector==2)&&(length==26||length==34||length==48);
        if(iface<0||iface>255||!(getLength||probe||set))throw new IOException("Control outside UVC video negotiation");
    }
}
