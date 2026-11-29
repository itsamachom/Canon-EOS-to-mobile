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
    /** A square on the corrected display, covering percent of the complete frame area. */
    public static float[] areaCrop(float cx,float cy,float pictureW,float pictureH,int percent){
        float ratio=Math.max(1,pictureW)/Math.max(1,pictureH),area=Math.max(1,Math.min(100,percent))/100f;
        area=Math.min(area,Math.min(ratio,1/ratio));
        float sw=(float)Math.sqrt(area/ratio),sh=(float)Math.sqrt(area*ratio);
        cx=Math.max(sw/2,Math.min(1-sw/2,cx));cy=Math.max(sh/2,Math.min(1-sh/2,cy));
        return new float[]{cx-sw/2,cy-sh/2,cx+sw/2,cy+sh/2};
    }

}
