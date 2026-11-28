package art.photoui.companion;
import java.util.Arrays;
/** Original optional JPEG luminance histogram and Sobel edge aid, not RAW/ML data. */
public final class MonitorAnalysis {
    public static void compute(int[] pixels,int w,int h,boolean peak,int[] luma,int[] bins,int[] marks){
        if(w<1||h<1||w>320||h>240||pixels.length<w*h||luma.length<w*h||bins.length!=128||marks.length<w*h)throw new IllegalArgumentException("ขนาดภาพวิเคราะห์ไม่ถูกต้อง");
        Arrays.fill(bins,0);Arrays.fill(marks,0,w*h,0);
        for(int i=0;i<w*h;i++){int c=pixels[i],v=(77*((c>>16)&255)+150*((c>>8)&255)+29*(c&255)+128)>>8;luma[i]=v;bins[v>>1]++;}
        if(peak)for(int y=1;y<h-1;y++)for(int x=1;x<w-1;x++){
            int i=y*w+x,a=i-w,b=i+w;
            int gx=-luma[a-1]+luma[a+1]-2*luma[i-1]+2*luma[i+1]-luma[b-1]+luma[b+1];
            int gy=-luma[a-1]-2*luma[a]-luma[a+1]+luma[b-1]+2*luma[b]+luma[b+1];
            if(Math.abs(gx)+Math.abs(gy)>=220)marks[i]=0xd7ff4128;
        }
    }
}
