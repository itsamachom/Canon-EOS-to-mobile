package art.photoui.companion;
import java.util.Arrays;
public final class MonitorAnalysisTest {
    public static void main(String[] args){int w=96,h=72;int[] rgb=new int[w*h],lum=new int[w*h],bins=new int[128],mask=new int[w*h];FocusPeaking detector=new FocusPeaking();
        Arrays.fill(rgb,0xff808080);MonitorAnalysis.compute(rgb,w,h,true,lum,bins,mask,5,detector,true);for(int m:mask)if(m!=0)throw new AssertionError("flat scene false peaks");int total=0;for(int n:bins)total+=n;if(total!=w*h)throw new AssertionError("histogram count");
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int v=((x/2+y/2)%2==0)?50:180;rgb[y*w+x]=0xff000000|(v<<16)|(v<<8)|v;}int[] original=rgb.clone();MonitorAnalysis.compute(rgb,w,h,true,lum,bins,mask,5,detector,true);int marked=0;for(int m:mask)if(m!=0)marked++;if(marked<1||marked>40||!Arrays.equals(rgb,original))throw new AssertionError("fine sparse detail / immutable RGB");
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int v=(int)Math.round(127.5*(1+Math.tanh((x-w/2)/7.0)));rgb[y*w+x]=0xff000000|(v<<16)|(v<<8)|v;}detector.reset();MonitorAnalysis.compute(rgb,w,h,true,lum,bins,mask,5,detector,true);for(int m:mask)if(m!=0)throw new AssertionError("wide defocused transition");
        System.out.println("PASS: HDMI histogram, flat/blur rejection, fine sparse detail and RGB preservation (synthetic host input)");
    }
}
