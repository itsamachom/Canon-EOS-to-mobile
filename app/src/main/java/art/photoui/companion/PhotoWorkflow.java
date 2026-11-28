package art.photoui.companion;
/** User intent survives lifecycle callbacks; only explicit monitor action reclaims the camera. */
public final class PhotoWorkflow {
    private boolean returnedToCamera;
    public PhotoWorkflow(boolean returned){returnedToCamera=returned;}
    public synchronized void returnCamera(){returnedToCamera=true;}
    public synchronized void startMonitor(){returnedToCamera=false;}
    public synchronized boolean returned(){return returnedToCamera;}
    public synchronized boolean autoResume(Long lastMode,boolean firstResume){return !returnedToCamera&&(firstResume||Long.valueOf(20).equals(lastMode));}
    public static boolean autoConnectMayStartPreview(boolean automatic,Long mode){return !automatic||Long.valueOf(20).equals(mode);}
}
