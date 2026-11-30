package art.photoui.companion;
import java.util.Arrays;
/** Explicit source-frame ROI, not OCR. Camera glyphs are pixels and cannot be identified infallibly. */
public final class PeakingArea {
    public static int[] bounds(int w,int h,int left,int top,int right,int bottom){
        if(w<1||h<1)throw new IllegalArgumentException("area dimensions");
        return new int[]{w*clamp(left)/100,h*clamp(top)/100,w-w*clamp(right)/100,h-h*clamp(bottom)/100};
    }
    public static int clamp(int value){return Math.max(0,Math.min(40,value));}
    public static void dilate(int[] marks,int[] out,int w,int h,int size,int[] area){
        if(w<1||h<1||marks.length<w*h||out.length<w*h)throw new IllegalArgumentException("area mask");
        Arrays.fill(out,0,w*h,0);int l=area==null?0:Math.max(0,area[0]),t=area==null?0:Math.max(0,area[1]),r=area==null?w:Math.min(w,area[2]),b=area==null?h:Math.min(h,area[3]);size=Math.max(1,Math.min(3,size));
        for(int y=t;y<b;y++)for(int x=l;x<r;x++)if(marks[y*w+x]!=0)for(int dy=0;dy<size&&y+dy<b;dy++)for(int dx=0;dx<size&&x+dx<r;dx++)out[(y+dy)*w+x+dx]=0xe6ff5030;
    }
}
