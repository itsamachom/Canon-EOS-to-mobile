package art.photoui.companion;

/** One pending image payload, one in-flight renderer. No display backlog or frame replay. */
public final class FrameSlot {
    public static final class Frame {
        public final byte[] jpeg; public final long receivedAt,usbMs,epoch;
        Frame(byte[] b,long at,long ms,long e){jpeg=b;receivedAt=at;usbMs=ms;epoch=e;}
    }
    private long epoch; private boolean active; private Frame latest;
    public synchronized long begin(){epoch++;active=true;latest=null;return epoch;}
    public synchronized void clear(){epoch++;active=false;latest=null;}
    public synchronized boolean current(long e){return active&&epoch==e;}
    public synchronized void offer(byte[] jpeg,long at,long ms,long e){
        if(active&&e==epoch&&jpeg!=null&&jpeg.length>0&&jpeg.length<=2*1024*1024)latest=new Frame(jpeg,at,ms,e);
    }
    public synchronized Frame take(){Frame f=latest;latest=null;return f;}
    public synchronized boolean hasFrame(){return latest!=null;}
}
