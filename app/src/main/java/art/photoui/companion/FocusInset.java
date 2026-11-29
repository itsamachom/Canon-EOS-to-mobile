package art.photoui.companion;
/** Place a square only in unused left/bottom viewport space; never shrink/cover main video. */
public final class FocusInset {
    public static int[] bounds(int w,int h,int left,int bottom,int maximum,int minimum,int gap){
        int leftSide=Math.min(maximum,Math.min(left-2*gap,h-2*gap));
        int bottomSide=Math.min(maximum,Math.min(h-bottom-2*gap,w-2*gap));
        int side=Math.max(leftSide,bottomSide);if(side<minimum)return null;
        return new int[]{gap,h-gap-side,gap+side,h-gap};
    }
    /** Normalized source crop preserves corrected display geometry inside a square inset. */
    public static float[] crop(float cx,float cy,float side,float pictureW,float pictureH,int zoom){
        float sw=Math.min(1,side/Math.max(1,pictureW)/zoom),sh=Math.min(1,side/Math.max(1,pictureH)/zoom);
        cx=Math.max(sw/2,Math.min(1-sw/2,cx));cy=Math.max(sh/2,Math.min(1-sh/2,cy));return new float[]{cx-sw/2,cy-sh/2,cx+sw/2,cy+sh/2};
    }
}
