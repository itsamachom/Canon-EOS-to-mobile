package art.photoui.companion;
import java.io.IOException;
/** UVC YUY2: Y0 U Y1 V, unsigned chroma, limited-range BT.601 (not Canon signed UYVY). */
public final class Yuy2 {
    public static void decode(byte[] bytes,int w,int h,int[] rgb)throws IOException{
        if(w<16||h<16||w>1920||h>1080||(w&1)!=0||bytes.length!=w*h*2||rgb.length<w*h)throw new IOException("Invalid UVC YUY2 frame");
        for(int p=0,i=0;p<bytes.length;p+=4){int u=(bytes[p+1]&255)-128,v=(bytes[p+3]&255)-128;rgb[i++]=pixel(bytes[p]&255,u,v);rgb[i++]=pixel(bytes[p+2]&255,u,v);}
    }
    private static int clamp(int n){return n<0?0:n>255?255:n;}
    private static int pixel(int y,int u,int v){int c=298*(y-16);return 0xff000000|(clamp((c+409*v+128)>>8)<<16)|(clamp((c-100*u-208*v+128)>>8)<<8)|clamp((c+516*u+128)>>8);}
}
