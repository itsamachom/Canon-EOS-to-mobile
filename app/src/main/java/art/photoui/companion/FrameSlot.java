package art.photoui.companion;
/** One pending UVC frame. Source tokens reject late callbacks from an old USB session. */
public final class FrameSlot {
    public static final class Frame {
        public final byte[] data;public final int encoding,width,height;public final long receivedAt,epoch,source;
        Frame(byte[] b,long at,long e,long s,int k,int w,int h){data=b;receivedAt=at;epoch=e;source=s;encoding=k;width=w;height=h;}
    }
    private long source,epoch;private boolean active;private Frame latest;
    public synchronized long startSource(){source++;epoch++;active=true;latest=null;return source;}
    public synchronized void stopSource(){source++;active=false;clearFrames();}
    public synchronized void clearFrames(){epoch++;latest=null;}
    public synchronized boolean current(long e){return active&&epoch==e;}
    public synchronized boolean sourceCurrent(long s){return active&&source==s;}
    public synchronized boolean offer(byte[] data,long at,long s,int encoding,int w,int h){
        if(active&&s==source&&data!=null&&data.length>0&&data.length<=UvcDescriptors.MAX_FRAME&&(encoding==0||encoding==1)&&w>=16&&w<=1920&&h>=16&&h<=1080&&(w&1)==0&&(encoding==0||data.length==w*h*2)){latest=new Frame(data,at,epoch,s,encoding,w,h);return true;}return false;
    }
    public synchronized Frame take(){Frame f=latest;latest=null;return f;}
    public synchronized boolean hasFrame(){return latest!=null;}
}
