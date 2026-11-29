package art.photoui.companion;
/** Bound consecutive dead-stream restarts; restore the budget after sustained complete USB frames. */
public final class UvcRecovery {
    private int consecutiveStalls;
    public boolean restart(long completeFrames,long spanMs){if(completeFrames>=3&&spanMs>=2000)consecutiveStalls=0;return ++consecutiveStalls<=2;}
    public int stalls(){return consecutiveStalls;}
}
