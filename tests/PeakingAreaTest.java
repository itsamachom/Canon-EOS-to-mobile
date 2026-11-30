package art.photoui.companion;
import java.util.Arrays;
/** Reproduces high-contrast HDMI HUD glyphs competing with real central detail. Synthetic only. */
public final class PeakingAreaTest {
    private static void require(boolean test,String message){if(!test)throw new AssertionError(message);}
    public static void main(String[] args){int w=160,h=120;int[] rgb=new int[w*h],luma=new int[w*h],bins=new int[128],marks=new int[w*h];Arrays.fill(rgb,0xff404040);
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){boolean hud=(y>=4&&y<14&&x<90)||(x<16&&y>22&&y<88)||(x>140&&y>20&&y<100)||(y>100&&x>20&&x<95);if(hud)rgb[y*w+x]=((x/2+y/3)%2==0)?0xff000000:0xffffffff;}
        for(int y=44;y<76;y++)for(int x=56;x<104;x++){int v=((x/2+y/2)%2==0)?50:180;rgb[y*w+x]=0xff000000|(v<<16)|(v<<8)|v;}
        int[] original=rgb.clone(),area=PeakingArea.bounds(w,h,20,16,18,22);
        MonitorAnalysis.compute(rgb,w,h,true,luma,bins,marks,5,new FocusPeaking(),true);int[] originalMarks=marks.clone(),fullBins=bins.clone();int hudMarks=0;for(int y=0;y<h;y++)for(int x=0;x<w;x++)if((x<area[0]||x>=area[2]||y<area[1]||y>=area[3])&&marks[y*w+x]!=0)hudMarks++;
        require(hudMarks>0,"fixture must reproduce peaking on HDMI HUD");
        MonitorAnalysis.compute(rgb,w,h,true,luma,bins,marks,5,new FocusPeaking(),true,area);int interior=0;for(int y=0;y<h;y++)for(int x=0;x<w;x++){boolean inside=x>=area[0]&&x<area[2]&&y>=area[1]&&y<area[3];if(!inside)require(marks[y*w+x]==0,"excluded HUD marked");else if(marks[y*w+x]!=0)interior++;}
        require(interior>0,"real central detail must remain");require(Arrays.equals(original,rgb),"decoded RGB must not be edited");require(Arrays.equals(fullBins,bins),"HUD exclusion must not alter full-frame histogram");
        int[] out=new int[w*h];for(int size=1;size<=3;size++){PeakingArea.dilate(marks,out,w,h,size,area);for(int y=0;y<h;y++)for(int x=0;x<w;x++)if(x<area[0]||x>=area[2]||y<area[1]||y>=area[3])require(out[y*w+x]==0,"dilation leaked into excluded HUD");}
        MonitorAnalysis.compute(rgb,w,h,true,luma,bins,marks,5,new FocusPeaking(),true,PeakingArea.bounds(w,h,0,0,0,0));require(Arrays.equals(originalMarks,marks),"full-frame mode must preserve original algorithm");
        int[] limited=PeakingArea.bounds(w,h,-1,100,200,-7);require(limited[0]==0&&limited[1]==h*40/100&&limited[2]==w-w*40/100&&limited[3]==h,"custom percentages are bounded");
        System.out.println("PASS: synthetic HDMI HUD rejection before peaking threshold, central detail retained, clipped 1/2/3px marks, full histogram/RGB preserved and full-frame compatibility");
    }
}
