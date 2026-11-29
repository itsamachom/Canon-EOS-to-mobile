package art.photoui.companion;
import android.content.Context;import android.view.*;import android.widget.FrameLayout;
/** Children: full viewport surface, message and compact docks. Scope/inset share the video canvas. */
public final class MonitorScreen extends FrameLayout {
    private int aspectW=16,aspectH=9;private boolean inset,scope;
    private MonitorLayout layout;
    public void tools(boolean focus,boolean chart){if(inset!=focus||scope!=chart){inset=focus;scope=chart;requestLayout();}}
    public boolean insetFits(){int w=Math.max(1,getWidth()-getPaddingLeft()-getPaddingRight()),h=Math.max(1,getHeight()-getPaddingTop()-getPaddingBottom());return new MonitorLayout(w,h,aspectW,aspectH,getResources().getDisplayMetrics().density,true,scope).inset!=null;}
    public void aspect(int w,int h){if(w>0&&h>0&&((long)aspectW*h!=(long)w*aspectH)){aspectW=w;aspectH=h;requestLayout();}}
    public MonitorScreen(Context c){super(c);}
    private int[] bounds(int child,int w,int h){if(child==0)return new int[]{0,0,w,h};if(child==1)return layout.video;if(child==2)return layout.leftTools;if(child==3)return layout.rightTools;return layout.scope==null?new int[]{0,0,1,1}:layout.scope;}
    @Override protected void onMeasure(int ws,int hs){int w=MeasureSpec.getSize(ws),h=MeasureSpec.getSize(hs);setMeasuredDimension(w,h);int iw=Math.max(1,w-getPaddingLeft()-getPaddingRight()),ih=Math.max(1,h-getPaddingTop()-getPaddingBottom());layout=new MonitorLayout(iw,ih,aspectW,aspectH,getResources().getDisplayMetrics().density,inset,scope);
        for(int i=0;i<getChildCount();i++){int[] b=bounds(i,iw,ih);getChildAt(i).measure(MeasureSpec.makeMeasureSpec(Math.max(1,b[2]-b[0]),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(Math.max(1,b[3]-b[1]),MeasureSpec.EXACTLY));}}
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){if(layout==null)return;int w=getMeasuredWidth()-getPaddingLeft()-getPaddingRight(),h=getMeasuredHeight()-getPaddingTop()-getPaddingBottom(),x=getPaddingLeft(),y=getPaddingTop();for(int i=0;i<getChildCount();i++){int[] a=bounds(i,w,h);getChildAt(i).layout(x+a[0],y+a[1],x+a[2],y+a[3]);}if(getChildCount()>0)((VideoSurface)getChildAt(0)).viewportLayout(layout);}
}
