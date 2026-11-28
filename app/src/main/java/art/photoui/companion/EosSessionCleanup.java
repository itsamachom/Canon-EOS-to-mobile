package art.photoui.companion;
import java.io.IOException;
/** Relinquish each owned remote stage, even if an earlier command failed. */
public final class EosSessionCleanup {
    public static void finish(EosCamera camera,boolean returnControls,boolean remote,boolean events,boolean opened)throws IOException{
        IOException failure=null;boolean photo=false;
        if(returnControls)try{camera.returnStillControls();photo=CameraModes.still(camera.properties.get(0xd105));}catch(IOException e){failure=e;}
        if(photo&&camera.operations.contains(0x911c))try{camera.call(0x911c);}catch(IOException e){failure=append(failure,e);}
        if(remote)try{camera.call(0x9114,0);}catch(IOException e){failure=append(failure,e);}
        // EOS shutdown sequence: 0 resets remote state, 1 restores the body display, then close PTP.
        // Use the display restoration step only after a fresh known-still mode read.
        if(remote&&photo)try{camera.call(0x9114,1);}catch(IOException e){failure=append(failure,e);}
        if(events)try{camera.call(0x9115,0);}catch(IOException e){failure=append(failure,e);}
        if(opened)try{camera.call(0x1003);}catch(IOException e){failure=append(failure,e);}
        if(failure!=null)throw failure;
    }
    private static IOException append(IOException first,IOException next){if(first==null)return next;first.addSuppressed(next);return first;}
}
