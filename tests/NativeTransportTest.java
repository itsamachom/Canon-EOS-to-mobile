package art.photoui.companion;
import java.io.IOException;
public final class NativeTransportTest {
    interface Task{void run()throws Exception;}static void rejects(Task t)throws Exception{try{t.run();}catch(IOException e){return;}throw new AssertionError("Expected native IOException");}
    public static void main(String[] args)throws Exception{
        rejects(()->UvcNative.create(-1));long h=UvcNative.create(0);try{rejects(()->UvcNative.run(h,0,1,1024,1024,1024,0,1024,b->{}));rejects(()->UvcNative.run(h,129,1,1024,1024,1024,0,1024,b->{}));UvcNative.stop(h);}finally{UvcNative.destroy(h);}
        System.out.println("PASS: JNI fd/bounds validation, non-USB ioctl failure and cleanup (host only)");
    }
}
