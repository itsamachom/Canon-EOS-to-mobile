package art.photoui.companion;
import java.io.*;import java.nio.file.*;import java.util.*;import java.util.zip.*;
public final class PreviewCodecTest {
    static int checks;static void check(boolean b,String text){if(!b)throw new AssertionError(text);checks++;}
    static byte[] raw(){byte[] d=new byte[32+720*480*2];int[] head={0x10000422,720,480,0,0,720,480,0x20003};for(int i=0;i<head.length;i++)Ptp.put(d,i*4,head[i],4);return d;}
    public static void main(String[] args)throws Exception{
        byte[] d=raw();check(PreviewCodec.signedUyvy(d),"verified header profile");int[] rgb=new int[720*480];PreviewCodec.decode(d,rgb);check(rgb[0]==0xff000000,"neutral zero black");
        Arrays.fill(d,32,d.length,(byte)0);d[33]=(byte)255;d[35]=(byte)128;PreviewCodec.decode(d,rgb);check(rgb[0]==0xffffffff&&rgb[1]==0xff808080,"separate luma values per UYVY pair");
        d[32]=(byte)-40;d[34]=(byte)60;PreviewCodec.decode(d,rgb);check(((rgb[1]>>16)&255)>128&&(rgb[1]&255)<128,"signed chroma order and red/blue signs");
        byte[] bad=d.clone();bad[0]=0;check(!PreviewCodec.signedUyvy(bad),"header signature rejected");bad=d.clone();bad[4]=1;check(!PreviewCodec.signedUyvy(bad),"unsupported width rejected");check(!PreviewCodec.signedUyvy(Arrays.copyOf(d,d.length-1)),"truncated pixel payload rejected");bad=d.clone();bad[28]=0;check(!PreviewCodec.signedUyvy(bad),"unknown packing rejected");
        boolean fail=false;try{PreviewCodec.decode(d,new int[2]);}catch(IOException e){fail=true;}check(fail,"output bounds");
        byte[] info=new byte[26];Ptp.put(info,14,123456789,8);check(CameraFields.freeBytes(info)==123456789,"actual storage info free byte offset");Arrays.fill(info,14,22,(byte)255);check(CameraFields.freeBytes(info)==-1,"unknown uint64 storage not shown as free capacity");check("MF".equals(CameraFields.focus(3L))&&CameraFields.focus(55L)==null,"known focus labels only");check(CameraFields.whiteBalance(0L).contains("Auto")&&CameraFields.whiteBalance(99L)==null,"WB source semantics");check(CameraFields.battery(2L).contains("100%")&&CameraFields.battery(100L)==null,"battery enum is not a literal percent");
        int w=64,h=48;int[] scene=new int[w*h],lum=new int[w*h],bins=new int[128],mask=new int[w*h];for(int y=0;y<h;y++)for(int x=0;x<w;x++)scene[y*w+x]=((x/8)%2)==0?0xff000000:0xffffffff;int[] copy=scene.clone();MonitorAnalysis.compute(scene,w,h,true,lum,bins,mask,5);int low=0;for(int m:mask)if(m!=0)low++;MonitorAnalysis.compute(copy,w,h,true,lum,bins,mask,30);int high=0;for(int m:mask)if(m!=0)high++;check(low>0&&high>low,"adjustable density changes real selected detail count");
        check(Arrays.equals(scene,copy),"analysis preserves source RGB pixels");
        int[] nativeY=new int[720*480],nativeMarks=new int[720*480],nativeBins=new int[128];MonitorAnalysis.fromCameraLuma(d,true,nativeY,nativeBins,nativeMarks,5,new FocusPeaking(),true);check(nativeY[0]==255&&nativeY[1]==128,"REC peaking uses camera Y before colour clipping");int nativeTotal=0;for(int n:nativeBins)nativeTotal+=n;check(nativeTotal==720*480,"camera-Y histogram covers every REC pixel");
        long[] expected={1736355565L,1809880689L};int real=0;
        for(String path:args){byte[] input=Files.readAllBytes(Paths.get(path));PreviewMonitorTest.Rig rig=new PreviewMonitorTest.Rig(20L);rig.port.payload=input;rig.monitor.step();check(rig.out.frames==1,"real REC response routes to monitor");byte[] payload=rig.camera.frame();check(PreviewCodec.signedUyvy(payload),"real REC sample exact validated profile");PreviewCodec.decode(payload,rgb);CRC32 crc=new CRC32();for(int pixel:rgb){crc.update(pixel&255);crc.update((pixel>>>8)&255);crc.update((pixel>>>16)&255);crc.update((pixel>>>24)&255);}check(crc.getValue()==expected[real],"all real decoded pixels match independent integer reference");real++;}
        System.out.println("PASS: "+checks+" preview codec/readout assertions; "+real+" private REC sample replays (not Android camera runtime)");
    }
}
