package art.photoui.companion;
import java.io.IOException;import java.util.*;
/** Bounded UVC descriptor reader. Only advertised MJPEG / YUY2 input streams are accepted. */
public final class UvcDescriptors {
    public static final int MJPEG=0,YUY2=1,MAX_FRAME=8*1024*1024;
    public static final class Mode {
        public final int iface,format,frame,encoding,width,height,interval,maxFrame;
        Mode(int i,int f,int n,int e,int w,int h,int t,int m){iface=i;format=f;frame=n;encoding=e;width=w;height=h;interval=t;maxFrame=m;}
        public String toString(){return (encoding==MJPEG?"MJPEG ":"YUY2 ")+width+"×"+height+" / "+String.format(Locale.US,"%.1f",10000000.0/interval)+" fps";}
    }
    public static final class Endpoint {
        public final int iface,alternate,address,kind,capacity,interval;
        Endpoint(int i,int a,int ep,int k,int c,int t){iface=i;alternate=a;address=ep;kind=k;capacity=c;interval=t;}
    }
    public final List<Mode> modes=new ArrayList<Mode>();public final List<Endpoint> endpoints=new ArrayList<Endpoint>();public int version=0x100,control=-1;
    private static int u16(byte[] b,int p){return (b[p]&255)|((b[p+1]&255)<<8);}
    private static long u32(byte[] b,int p){return (b[p]&255L)|((b[p+1]&255L)<<8)|((b[p+2]&255L)<<16)|((b[p+3]&255L)<<24);}
    public static UvcDescriptors parse(byte[] b)throws IOException{
        if(b==null||b.length<9||b.length>65536)throw new IOException("UVC descriptors missing/oversized");UvcDescriptors out=new UvcDescriptors();
        int iface=-1,alt=0,cls=0,sub=0,format=0,encoding=-1;
        for(int p=0;p<b.length;){int n=b[p]&255;if(n<2||p+n>b.length)throw new IOException("Invalid USB descriptor length");int type=b[p+1]&255;
            if(type==4){if(n<9)throw new IOException("Short interface descriptor");iface=b[p+2]&255;alt=b[p+3]&255;cls=b[p+5]&255;sub=b[p+6]&255;format=0;encoding=-1;if(cls==14&&sub==1&&out.control<0)out.control=iface;}
            if(type==0x24&&cls==14){if(n<3)throw new IOException("Short UVC descriptor");int st=b[p+2]&255;
                if(sub==1&&st==1&&n>=5)out.version=u16(b,p+3);
                if(sub==2){
                    if(st==6){if(n<11)throw new IOException("Short MJPEG format");format=b[p+3]&255;encoding=MJPEG;}
                    else if(st==4){if(n<27)throw new IOException("Short uncompressed format");format=b[p+3]&255;byte[] guid={'Y','U','Y','2',0,0,16,0,(byte)128,0,0,(byte)170,0,56,(byte)155,113};encoding=YUY2;for(int j=0;j<16;j++)if(b[p+5+j]!=guid[j])encoding=-1;if((b[p+21]&255)!=16)encoding=-1;}
                    else if(st==0x10||st==0x0c){format=0;encoding=-1;}
                    else if((st==7&&encoding==MJPEG)||(st==5&&encoding==YUY2)){
                        if(n<26)throw new IOException("Short frame descriptor");int w=u16(b,p+5),h=u16(b,p+7),count=b[p+25]&255;long max=u32(b,p+17);long interval=Long.MAX_VALUE;
                        if(count==0){if(n<38)throw new IOException("Short continuous intervals");long lo=u32(b,p+26),hi=u32(b,p+30),step=u32(b,p+34);if(lo<1||hi<lo||step<1)throw new IOException("Invalid continuous intervals");long want=Math.max(333333,lo);interval=lo+((want-lo+step-1)/step)*step;if(interval>hi)interval=lo+((hi-lo)/step)*step;}
                        else{if(n<26+4*count)throw new IOException("Short discrete intervals");long fastest=Long.MAX_VALUE;for(int j=0;j<count;j++){long t=u32(b,p+26+4*j);if(t<1)throw new IOException("Invalid interval");fastest=Math.min(fastest,t);if(t>=333333)interval=Math.min(interval,t);}if(interval==Long.MAX_VALUE)interval=fastest;}
                        if(w>=16&&h>=16&&w<=1920&&h<=1080&&(w&1)==0&&max>0&&max<=MAX_FRAME&&interval<=Integer.MAX_VALUE&&format>0&&(b[p+3]&255)>0){int expected=encoding==YUY2?w*h*2:(int)max;out.modes.add(new Mode(iface,format,b[p+3]&255,encoding,w,h,(int)interval,expected));}
                    }
                }
            }
            if(type==5&&cls==14&&sub==2){if(n<7)throw new IOException("Short endpoint descriptor");int ep=b[p+2]&255,kind=b[p+3]&3,packet=u16(b,p+4),capacity=(packet&2047)*(1+((packet>>11)&3));if((ep&128)!=0&&(kind==1||kind==2)&&capacity>0&&capacity<=3072)out.endpoints.add(new Endpoint(iface,alt,ep,kind,capacity,b[p+6]&255));}
            p+=n;
        }
        if(out.control<0||out.modes.isEmpty())throw new IOException("Capture ไม่ประกาศ UVC MJPEG/YUY2 ที่รองรับ (สูงสุด 1920×1080)");return out;
    }
    public List<Mode> ranked(final boolean lowBandwidth){List<Mode> list=new ArrayList<Mode>(modes);Collections.sort(list,new Comparator<Mode>(){public int compare(Mode a,Mode b){return Long.compare(score(a,lowBandwidth),score(b,lowBandwidth));}});return list;}
    private static long score(Mode m,boolean low){int target=low?640*480:1280*720;return (m.encoding==YUY2?100000000L:0)+Math.abs(m.width*m.height-target)+(m.interval>666667?5000000L:0);}
    public Endpoint endpoint(Mode mode,long payload)throws IOException{
        Endpoint best=null;for(Endpoint e:endpoints)if(e.iface==mode.iface&&(e.kind==2||(payload>0&&e.capacity>=payload))&&(best==null||(e.kind==2&&best.kind!=2)||(e.kind==best.kind&&e.capacity<best.capacity)))best=e;
        if(best==null)throw new IOException("UVC bandwidth/endpoint ไม่รองรับ payload "+payload);return best;
    }
}
