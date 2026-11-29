package art.photoui.companion;
import java.io.IOException;
/** Bounded little-endian fields used by UVC descriptors and video probe controls. */
public final class UsbBytes {
    private static void bounds(byte[] b,int p,int n)throws IOException{if(b==null||p<0||n<1||p>b.length-n)throw new IOException("USB field out of bounds");}
    public static int u16(byte[] b,int p)throws IOException{bounds(b,p,2);return (b[p]&255)|((b[p+1]&255)<<8);}
    public static long u32(byte[] b,int p)throws IOException{bounds(b,p,4);return (b[p]&255L)|((b[p+1]&255L)<<8)|((b[p+2]&255L)<<16)|((b[p+3]&255L)<<24);}
    public static void put(byte[] b,int p,long value,int n)throws IOException{if(n!=2&&n!=4)throw new IOException("Unsupported USB field width");bounds(b,p,n);for(int i=0;i<n;i++)b[p+i]=(byte)(value>>>(8*i));}
}
