package art.photoui.companion;
import java.io.*;
/** Verified 600D recording payload: 32-byte header, 720x480 signed UYVY. */
public final class PreviewCodec {
    public static boolean signedUyvy(byte[] b){
        if(b==null||b.length!=32+720*480*2)return false;
        try{return Ptp.u32(b,0)==0x10000422L&&Ptp.u32(b,4)==720&&Ptp.u32(b,8)==480&&Ptp.u32(b,12)==0&&Ptp.u32(b,16)==0&&Ptp.u32(b,20)==720&&Ptp.u32(b,24)==480&&Ptp.u32(b,28)==0x00020003L;}catch(IOException e){return false;}
    }
    public static int[] dimensions(byte[] b)throws IOException{return signedUyvy(b)?new int[]{720,480}:JpegBounds.dimensions(b);}
    private static int clamp(int v){return Math.max(0,Math.min(255,v));}
    private static int rgb(int y,int u,int v){int r=clamp(y+((1436*v+512)>>10)),g=clamp(y-((352*u+731*v+512)>>10)),b=clamp(y+((1815*u+512)>>10));return 0xff000000|(r<<16)|(g<<8)|b;}
    public static void decode(byte[] data,int[] out)throws IOException{
        if(!signedUyvy(data)||out.length<720*480)throw new IOException("ไม่ใช่ signed UYVY 600D ที่ยืนยันแล้ว");
        for(int p=32,i=0;p<data.length;p+=4){int u=data[p],v=data[p+2];out[i++]=rgb(data[p+1]&255,u,v);out[i++]=rgb(data[p+3]&255,u,v);}
    }
}
