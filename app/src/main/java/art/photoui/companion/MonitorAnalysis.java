package art.photoui.companion;
import java.util.Arrays;
/** Original sparse, thin high-frequency aid; not ML screen data or an optical focus verdict. */
public final class MonitorAnalysis {
    public static void compute(int[] pixels,int w,int h,boolean peak,int[] luma,int[] bins,int[] marks){
        compute(pixels,w,h,peak,luma,bins,marks,10);
    }
    public static void compute(int[] pixels,int w,int h,boolean peak,int[] luma,int[] bins,int[] marks,int perThousand){
        if(w<1||h<1||w>640||h>480||pixels.length<w*h||luma.length<w*h||bins.length!=128||marks.length<w*h)throw new IllegalArgumentException("ขนาดภาพวิเคราะห์ไม่ถูกต้อง");
        Arrays.fill(bins,0);Arrays.fill(marks,0,w*h,0);
        for(int i=0;i<w*h;i++){int c=pixels[i],v=(77*((c>>16)&255)+150*((c>>8)&255)+29*(c&255)+128)>>8;luma[i]=v;bins[v>>1]++;}
        if(!peak)return;
        // Reuse the now-unneeded RGB array for scores; reject broad soft transitions.
        Arrays.fill(pixels,0,w*h,0);int[] distribution=new int[256];
        for(int y=2;y<h-2;y++)for(int x=2;x<w-2;x++){
            int i=y*w+x,dx=Math.abs(luma[i+1]-luma[i-1]),dy=Math.abs(luma[i+w]-luma[i-w]);
            int slope=dx+dy,detail=Math.abs(4*luma[i]-luma[i-1]-luma[i+1]-luma[i-w]-luma[i+w]);
            if(detail<40||slope<60||detail*3<slope)continue;
            pixels[i]=Math.min(255,detail);
        }
        for(int y=2;y<h-2;y++)for(int x=2;x<w-2;x++){
            int i=y*w+x,score=pixels[i];if(score==0)continue;
            boolean horizontal=Math.abs(luma[i+1]-luma[i-1])>=Math.abs(luma[i+w]-luma[i-w]);int step=horizontal?1:w;
            if(score>=pixels[i-step]&&score>pixels[i+step]){marks[i]=score;distribution[score]++;}
        }
        // Strongest ~1% of pixels; stable spatial sampling handles tied scores without thick bands.
        int budget=Math.max(1,w*h*Math.max(5,Math.min(30,perThousand))/1000),above=0,threshold=255;
        for(;threshold>40;threshold--){if(above+distribution[threshold]>=budget)break;above+=distribution[threshold];}
        int remaining=Math.max(0,budget-above),ties=distribution[threshold];
        for(int i=0;i<w*h;i++){int s=marks[i];boolean keep=s>threshold;
            if(s==threshold&&s>0){long hash=((i%w)*73856093L)^((i/w)*19349663L);keep=ties<=remaining||(hash&0x7fffffffL)%Math.max(1,ties)<remaining;}
            marks[i]=keep?0xb0ff6040:0;
        }
    }
}
