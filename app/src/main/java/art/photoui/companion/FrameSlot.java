package art.photoui.companion;

/** One pending image payload, one in-flight renderer. No display backlog or frame replay. */
public final class FrameSlot {
    public static final class Frame {
        public final int encoding,width,height;public final byte[] jpeg; public final long receivedAt,usbMs,epoch;
        Frame(byte[] b,long at,long ms,long e){this(b,at,ms,e,0,0,0);}
        Frame(byte[] b,long at,long ms,long e,int k,int w,int h){jpeg=b;receivedAt=at;usbMs=ms;epoch=e;encoding=k;width=w;height=h;}
    }
    private long epoch; private boolean active; private Frame latest;
    public synchronized long begin(){epoch++;active=true;latest=null;return epoch;}
    public synchronized void clear(){epoch++;active=false;latest=null;}
    public synchronized boolean current(long e){return active&&epoch==e;}
    public synchronized void offer(byte[] jpeg,long at,long ms,long e){
        if(active&&e==epoch&&jpeg!=null&&jpeg.length>0&&jpeg.length<=2*1024*1024)latest=new Frame(jpeg,at,ms,e);
    }
    public synchronized void offerUvc(byte[] data,long at,long ms,long e,int encoding,int w,int h){
        if(active&&e==epoch&&data!=null&&data.length>0&&data.length<=UvcDescriptors.MAX_FRAME&&(encoding==0||encoding==1)&&w>=16&&w<=1920&&h>=16&&h<=1080&&(w&1)==0&&(encoding==0||data.length==w*h*2))latest=new Frame(data,at,ms,e,encoding,w,h);
    }
    public synchronized Frame take(){Frame f=latest;latest=null;return f;}
    public synchronized boolean hasFrame(){return latest!=null;}
}
