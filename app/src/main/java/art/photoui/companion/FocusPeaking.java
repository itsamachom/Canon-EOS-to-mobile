package art.photoui.companion;
import java.util.Arrays;
/** Original implementation of standard detail analysis, informed by ML's documented approach.
 * No ML code/overlay is embedded. Per-pixel Laplacian, optional edge suppression, adaptive threshold.
 */
public final class FocusPeaking {
    private final int[] scores=new int[256];private int threshold=64,width,height;
    public void reset(){threshold=64;width=height=0;}
    public int threshold(){return threshold;}
    public void apply(int[] luminance,int w,int h,int[] mask,int density,boolean filterEdges){
        apply(luminance,w,h,mask,density,filterEdges,null);
    }
    public void apply(int[] luminance,int w,int h,int[] mask,int density,boolean filterEdges,int[] area){
        if(w<1||h<1||w>720||h>480||luminance.length<w*h||mask.length<w*h)throw new IllegalArgumentException("Peaking bounds");
        if(width!=w||height!=h){reset();width=w;height=h;}Arrays.fill(mask,0,w*h,0);Arrays.fill(scores,0);
        int left=area==null?2:Math.max(2,area[0]+1),top=area==null?2:Math.max(2,area[1]+1),right=area==null?w-2:Math.min(w-2,area[2]-1),bottom=area==null?h-2:Math.min(h-2,area[3]-1);
        int samples=0,candidates=0;
        for(int y=top;y<bottom;y++)for(int x=left;x<right;x++){int p=y*w+x;int centre=luminance[p],a=luminance[p-1],b=luminance[p+1],c=luminance[p-w],d=luminance[p+w];
            int span=Math.max(centre,Math.max(Math.max(a,b),Math.max(c,d)))-Math.min(centre,Math.min(Math.min(a,b),Math.min(c,d)));
            int curvature=Math.abs((centre-a)+(centre-b)+(centre-c)+(centre-d));
            int edge=Math.max(Math.abs(a-b),Math.abs(c-d));int detail=span<20?0:Math.min(255,Math.max(0,curvature-(filterEdges?edge/2:0))*2);
            mask[p]=detail;samples++;if(detail>=24){scores[detail]++;candidates++;}}
        int goal=Math.max(1,samples*Math.max(5,Math.min(30,density))/1000),above=0,cut=255;
        for(;cut>24;cut--){if(above+scores[cut]>=goal)break;above+=scores[cut];}
        int delta=cut-threshold;int step=delta/3;if(step==0&&delta!=0)step=delta>0?1:-1;threshold=Math.max(24,Math.min(255,threshold+Math.max(-8,Math.min(8,step))));
        int render=Math.max(cut,threshold),remaining=Math.max(0,goal-above),ties=scores[cut],first=-1,shown=0;
        for(int y=top;y<bottom;y++)for(int x=left;x<right;x++){int p=y*w+x,v=mask[p];mask[p]=0;if(v<render)continue;if(first<0)first=p;
            long hash=(x*73856093L)^(y*19349663L);if(v==cut&&ties>remaining&&(hash&0x7fffffffL)%Math.max(1,ties)>=remaining)continue;mask[p]=0xe6ff5030;shown++;}
        if(shown==0&&candidates>0&&first>=0)mask[first]=0xe6ff5030;
    }
}
