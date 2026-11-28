package art.photoui.companion;
import android.content.Context;import android.view.*;import android.widget.FrameLayout;
/** Children: video, message, left scroll rail, right rail. */
public final class MonitorScreen extends FrameLayout {
    private int aspectW=3,aspectH=2;
    public void aspect(int w,int h){if(w>0&&h>0&&((long)aspectW*h!=(long)w*aspectH)){aspectW=w;aspectH=h;requestLayout();}}
    public MonitorScreen(Context c){super(c);}
    @Override protected void onMeasure(int ws,int hs){int w=MeasureSpec.getSize(ws),h=MeasureSpec.getSize(hs);setMeasuredDimension(w,h);int iw=Math.max(1,w-getPaddingLeft()-getPaddingRight()),ih=Math.max(1,h-getPaddingTop()-getPaddingBottom());MonitorGeometry g=new MonitorGeometry(iw,ih,dp(104),dp(58),0,aspectW,aspectH);
        for(int i=0;i<getChildCount();i++){int cw=i<2?g.right-g.left:i==2?g.left:i==3?iw-g.right:g.right-g.left;int ch=i<2?g.bottom-g.top:i<4?g.footerTop:ih-g.footerTop;getChildAt(i).measure(MeasureSpec.makeMeasureSpec(Math.max(1,cw),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(Math.max(1,ch),MeasureSpec.EXACTLY));}}
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){int w=getMeasuredWidth()-getPaddingLeft()-getPaddingRight(),h=getMeasuredHeight()-getPaddingTop()-getPaddingBottom();MonitorGeometry g=new MonitorGeometry(w,h,dp(104),dp(58),0,aspectW,aspectH);int x=getPaddingLeft(),y=getPaddingTop();
        for(int i=0;i<getChildCount();i++){int left=i<2?g.left:i==2?0:i==3?g.right:g.left;int top=i<2?g.top:i<4?0:g.footerTop;View v=getChildAt(i);v.layout(x+left,y+top,x+left+v.getMeasuredWidth(),y+top+v.getMeasuredHeight());}}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
