package art.photoui.companion;
import java.io.*;
public final class JpegBounds {
    public static int[] dimensions(byte[] b)throws IOException{
        if(b.length<4||(b[0]&255)!=255||(b[1]&255)!=216)throw new IOException("ไม่ใช่ JPEG");int p=2;
        while(p<b.length){
            if((b[p++]&255)!=255)throw new IOException("JPEG marker ไม่ถูกต้อง");while(p<b.length&&(b[p]&255)==255)p++;
            if(p>=b.length)break;int marker=b[p++]&255;if(marker==0xd9||marker==0xda)break;
            if(marker==0x01||(marker>=0xd0&&marker<=0xd8))continue;
            if(p>b.length-2)break;int n=((b[p]&255)<<8)|(b[p+1]&255);
            if(n<2||n>b.length-p)throw new IOException("JPEG segment ไม่ครบ");
            boolean sof=marker>=0xc0&&marker<=0xcf&&marker!=0xc4&&marker!=0xc8&&marker!=0xcc;
            if(sof){if(n<8)break;int h=((b[p+3]&255)<<8)|(b[p+4]&255),w=((b[p+5]&255)<<8)|(b[p+6]&255);
                if(w<=0||h<=0||w*(long)h>12000000)break;return new int[]{w,h};}
            p+=n;
        }throw new IOException("อ่านขนาด JPEG ไม่ได้");
    }
}
