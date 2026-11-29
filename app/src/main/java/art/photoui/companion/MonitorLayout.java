package art.photoui.companion;
/** Single layout model shared by Android views and the video renderer. Pixels in, pixels out.
 * Fixed docks are outside the entire received frame; no overlay drawer or auto-hide mode.
 */
public final class MonitorLayout {
    public final int[] video,leftTools,rightTools,scope,inset;
    public final int rightColumns;
    public static final int RIGHT_ACTIONS=3;
    private static int px(float dp,float density){return Math.max(1,Math.round(dp*density));}
    public MonitorLayout(int width,int height,int aw,int ah,float density,boolean focus,boolean graph){
        int w=Math.max(1,width),h=Math.max(1,height),gap=px(4,density),button=px(48,density);
        rightColumns=h<RIGHT_ACTIONS*button+2*gap?2:1;
        int rightWidth=Math.min(w/4,px(56,density)*rightColumns),leftWidth=Math.min(w/3,px(120,density));
        MonitorGeometry main=new MonitorGeometry(w,h,leftWidth,rightWidth,0,aw,ah);
        video=new int[]{main.left,main.top,main.right,main.bottom};
        int controlWidth=Math.max(1,Math.min(px(56,density),main.left-2*gap));
        leftTools=new int[]{gap,gap,gap+controlWidth,Math.min(h-gap,gap+px(168,density))};
        rightTools=new int[]{w-rightWidth,0,w,Math.min(h,((RIGHT_ACTIONS+rightColumns-1)/rightColumns)*button+2*gap)};
        int available=Math.max(0,h-gap-leftTools[3]-gap),chartHeight=graph?Math.min(px(64,density),available):0;
        int side=focus?Math.min(px(160,density),Math.min(leftWidth-2*gap,available-(graph?chartHeight+gap:0))):0;
        // Prefer a usable >=64dp magnifier; reduce chart height first, never overlap the controls.
        if(focus&&graph&&side<px(64,density)&&available>=px(64,density)+px(40,density)+gap){chartHeight=px(40,density);side=Math.min(px(160,density),Math.min(leftWidth-2*gap,available-chartHeight-gap));}
        inset=side>=px(64,density)?new int[]{gap,h-gap-side,gap+side,h-gap}:null;
        int chartBottom=inset==null?h-gap:inset[1]-gap,chartTop=Math.max(leftTools[3]+gap,chartBottom-chartHeight);
        int chartWidth=Math.min(px(160,density),leftWidth-2*gap);
        scope=graph&&chartWidth>=px(48,density)&&chartBottom-chartTop>=px(32,density)?new int[]{gap,chartTop,gap+chartWidth,chartBottom}:null;
    }
    public static boolean intersects(int[] a,int[] b){return a!=null&&b!=null&&a[0]<b[2]&&a[2]>b[0]&&a[1]<b[3]&&a[3]>b[1];}
}
