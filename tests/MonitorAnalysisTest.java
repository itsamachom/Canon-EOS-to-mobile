package art.photoui.companion;
import java.util.Arrays;
public final class MonitorAnalysisTest {
    public static void main(String[] args){int w=96,h=72;int[] rgb=new int[w*h],lum=new int[w*h],bins=new int[128],mask=new int[w*h];FocusPeaking detector=new FocusPeaking();
        Arrays.fill(rgb,0xff808080);MonitorAnalysis.compute(rgb,w,h,true,lum,bins,mask,5,detector,true);for(int m:mask)if(m!=0)throw new AssertionError("flat scene false peaks");int total=0;for(int n:bins)total+=n;if(total!=w*h)throw new AssertionError("histogram count");
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int v=((x/2+y/2)%2==0)?50:180;rgb[y*w+x]=0xff000000|(v<<16)|(v<<8)|v;}int[] original=rgb.clone();MonitorAnalysis.compute(rgb,w,h,true,lum,bins,mask,5,detector,true);int marked=0;for(int m:mask)if(m!=0)marked++;if(marked<1||marked>40||!Arrays.equals(rgb,original))throw new AssertionError("fine sparse detail / immutable RGB");
        for(int y=0;y<h;y++)for(int x=0;x<w;x++){int v=(int)Math.round(127.5*(1+Math.tanh((x-w/2)/7.0)));rgb[y*w+x]=0xff000000|(v<<16)|(v<<8)|v;}detector.reset();MonitorAnalysis.compute(rgb,w,h,true,lum,bins,mask,5,detector,true);for(int m:mask)if(m!=0)throw new AssertionError("wide defocused transition");
        int[] cells=new int[128*64];int[] ramp=new int[256*2];
        for(int y=0;y<2;y++)for(int x=0;x<256;x++)ramp[y*256+x]=x;
        PreviewTools.waveform(ramp,256,2,cells);int count=0;for(int n:cells)count+=n;
        if(count!=512||cells[63*128]==0||cells[127]==0)throw new AssertionError("waveform range/orientation/count");
        Arrays.fill(ramp,0);PreviewTools.waveform(ramp,256,2,cells);if(cells[127]!=0||cells[63*128]!=4)throw new AssertionError("waveform clears previous frame");
        int limit=PreviewTools.threshold(95);if(limit!=243)throw new AssertionError("95 percent threshold");
        if(PreviewTools.zebra(242,limit,0,0)||!PreviewTools.zebra(243,limit,0,0)||PreviewTools.zebra(255,limit,5,0))throw new AssertionError("zebra threshold and stripe");
        if(PreviewTools.threshold(100)!=255||!PreviewTools.zebra(255,255,0,0))throw new AssertionError("white clipping endpoint");
        System.out.println("PASS: HDMI histogram, flat/blur rejection, fine sparse detail RGB preservation, Zebra threshold and Waveform mapping (synthetic host input)");
    }
}
