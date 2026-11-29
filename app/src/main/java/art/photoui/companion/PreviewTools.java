package art.photoui.companion;
import java.util.Arrays;
/** Phone-side tools for decoded RGB preview. Levels are preview values, not sensor/RAW exposure. */
public final class PreviewTools {
    public static final int WAVE_W=128,WAVE_H=64;
    public static int threshold(int percent){return (Math.max(50,Math.min(100,percent))*255+99)/100;}
    public static void waveform(int[] luma,int w,int h,int[] cells){
        if(w<1||h<1||luma.length<w*h||cells.length!=WAVE_W*WAVE_H)throw new IllegalArgumentException("waveform size");
        Arrays.fill(cells,0);for(int y=0;y<h;y++)for(int x=0;x<w;x++){int level=Math.max(0,Math.min(255,luma[y*w+x]));cells[(63-level*63/255)*128+x*128/w]++;}
    }
    public static boolean zebra(int value,int threshold,int x,int y){return value>=threshold&&((x+y)%10)<3;}
    /** Normalized source region. Zoom is explicitly requested; 1x always includes every pixel. */
    public static float[] region(int zoom,float cx,float cy){
        return region((float)(zoom==2||zoom==4?zoom:1),cx,cy);
    }
    public static float[] region(float zoom,float cx,float cy){
        if(Float.isNaN(zoom)||Float.isInfinite(zoom))zoom=1;zoom=Math.max(1,Math.min(4,zoom));float span=1f/zoom,half=span/2;
        cx=Float.isNaN(cx)?0.5f:Math.max(half,Math.min(1-half,cx));cy=Float.isNaN(cy)?0.5f:Math.max(half,Math.min(1-half,cy));
        return new float[]{cx-half,cy-half,cx+half,cy+half};
    }
}
