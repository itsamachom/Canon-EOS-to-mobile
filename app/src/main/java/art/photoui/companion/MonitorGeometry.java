package art.photoui.companion;
/** Separate side rails; the native layout reserves no footer over the scene. */
public final class MonitorGeometry {
    public final int left,top,right,bottom,footerTop,width,height;
    public MonitorGeometry(int w,int h,int rail,int footer){this(w,h,rail,rail,footer);}
    public MonitorGeometry(int w,int h,int leftRail,int rightRail,int footer){
        this(w,h,leftRail,rightRail,footer,3,2);
    }
    public MonitorGeometry(int w,int h,int leftRail,int rightRail,int footer,int aspectW,int aspectH){
        width=Math.max(1,w);height=Math.max(1,h);footerTop=Math.max(1,height-Math.min(footer,height/3));
        int l=Math.min(leftRail,width/3),r=Math.min(rightRail,width/3),inner=Math.max(1,width-l-r);float scale=Math.min(inner/(float)Math.max(1,aspectW),footerTop/(float)Math.max(1,aspectH));
        int vw=Math.max(1,(int)(aspectW*scale)),vh=Math.max(1,(int)(aspectH*scale));left=l+(inner-vw)/2;right=left+vw;top=(footerTop-vh)/2;bottom=top+vh;
    }
}
