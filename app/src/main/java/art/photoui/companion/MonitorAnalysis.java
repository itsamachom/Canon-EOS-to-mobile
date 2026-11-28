package art.photoui.companion;
import java.util.Arrays;
/** Original phone-side preview analysis; not ML overlay or a focus-confirmation signal. */
public final class MonitorAnalysis {
    public static void compute(int[] pixels,int w,int h,boolean peak,int[] luma,int[] bins,int[] marks){compute(pixels,w,h,peak,luma,bins,marks,10);}
    public static void compute(int[] pixels,int w,int h,boolean peak,int[] luma,int[] bins,int[] marks,int density){compute(pixels,w,h,peak,luma,bins,marks,density,new FocusPeaking(),true);}
    public static void compute(int[] pixels,int w,int h,boolean peak,int[] luma,int[] bins,int[] marks,int density,FocusPeaking detector,boolean filterEdges){
        if(w<1||h<1||w>720||h>480||pixels.length<w*h||luma.length<w*h||bins.length!=128||marks.length<w*h)throw new IllegalArgumentException("ขนาดภาพวิเคราะห์ไม่ถูกต้อง");
        Arrays.fill(bins,0);for(int i=0;i<w*h;i++){int c=pixels[i],v=(77*((c>>16)&255)+150*((c>>8)&255)+29*(c&255)+128)>>8;luma[i]=v;bins[v>>1]++;}
        if(peak)detector.apply(luma,w,h,marks,density,filterEdges);else Arrays.fill(marks,0,w*h,0);
    }
    public static void fromCameraLuma(byte[] raw,boolean peak,int[] luma,int[] bins,int[] marks,int density,FocusPeaking detector,boolean filterEdges)throws java.io.IOException{
        if(!PreviewCodec.signedUyvy(raw)||luma.length<720*480||marks.length<720*480||bins.length!=128)throw new java.io.IOException("UYVY analysis bounds");
        Arrays.fill(bins,0);for(int p=32,i=0;p<raw.length;p+=4){int a=raw[p+1]&255,b=raw[p+3]&255;luma[i++]=a;luma[i++]=b;bins[a>>1]++;bins[b>>1]++;}
        if(peak)detector.apply(luma,720,480,marks,density,filterEdges);else Arrays.fill(marks,0,720*480,0);
    }
}
