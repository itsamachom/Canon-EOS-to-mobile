package art.photoui.companion;
import java.io.IOException;
/** Accept bounded actual MJPEG SOF dimensions across a source transition, not the stale PROBE size. */
public final class UvcFrameFormat {
    public static int[] dimensions(byte[] bytes,int encoding,int selectedWidth,int selectedHeight)throws IOException{
        int[] size;
        if(encoding==UvcDescriptors.MJPEG)size=JpegBounds.dimensions(bytes);
        else if(encoding==UvcDescriptors.YUY2){if(selectedWidth<16||selectedWidth>1920||selectedHeight<16||selectedHeight>1080||(selectedWidth&1)!=0||bytes.length!=selectedWidth*selectedHeight*2)throw new IOException("UVC YUY2 payload size changed; renegotiate capture");size=new int[]{selectedWidth,selectedHeight};}
        else throw new IOException("Unsupported UVC frame encoding");
        if(bytes.length>UvcDescriptors.MAX_FRAME||size[0]<16||size[1]<16||size[0]>1920||size[1]>1080)throw new IOException("Actual UVC frame exceeds 1920×1080 bounds");return size;
    }
}
