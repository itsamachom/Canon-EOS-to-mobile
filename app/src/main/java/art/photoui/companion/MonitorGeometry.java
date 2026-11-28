package art.photoui.companion;
/** Device-independent rectangles keep every control and footer OUTSIDE the picture. */
public final class MonitorGeometry {
    public final int left,top,right,bottom,footerTop,width,height;
    public MonitorGeometry(int w,int h,int rail,int footer){
        width=Math.max(1,w);height=Math.max(1,h);footerTop=Math.max(1,height-Math.min(footer,height/3));
        int inner=Math.max(1,width-Math.min(rail*2,width/2));float scale=Math.min(inner/3f,footerTop/2f);
        int vw=Math.max(1,(int)(3*scale)),vh=Math.max(1,(int)(2*scale));left=(width-vw)/2;right=left+vw;top=(footerTop-vh)/2;bottom=top+vh;
    }
}
