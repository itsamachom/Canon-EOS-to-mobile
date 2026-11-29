package art.photoui.companion;
import android.content.Context;import android.view.*;import android.widget.FrameLayout;
/** Video is always maximum contain-fit. Transient drawers never reserve picture space.
 * Children: video, message, left drawer, right drawer, optional scope, menu button.
 */
public final class MonitorScreen extends FrameLayout {
    private int aspectW=16,aspectH=9;private boolean inset;
    public void focusInset(boolean enabled){inset=enabled;requestLayout();}
    public void aspect(int w,int h){if(w>0&&h>0&&((long)aspectW*h!=(long)w*aspectH)){aspectW=w;aspectH=h;requestLayout();}}
    public void controls(boolean visible){for(int i=2;i<=3&&i<getChildCount();i++)getChildAt(i).setVisibility(visible?VISIBLE:GONE);}
    public MonitorScreen(Context c){super(c);}
    private MonitorGeometry geometry(int w,int h){return new MonitorGeometry(w,h,0,0,0,aspectW,aspectH);}
    @Override protected void onMeasure(int ws,int hs){int w=MeasureSpec.getSize(ws),h=MeasureSpec.getSize(hs);setMeasuredDimension(w,h);int iw=Math.max(1,w-getPaddingLeft()-getPaddingRight()),ih=Math.max(1,h-getPaddingTop()-getPaddingBottom());MonitorGeometry g=geometry(iw,ih);
        for(int i=0;i<getChildCount();i++){int cw=i==0?iw:i==1?g.right-g.left:i==2?Math.min(dp(104),iw/3):i==3||i==5?Math.min(dp(48),iw/3):Math.min(dp(120),iw/3);int ch=i==0?ih:i==1?g.bottom-g.top:i==2?Math.max(1,ih-dp(98)):i==3?Math.max(1,ih-dp(52)):i==4?Math.min(dp(90),ih/3):dp(48);getChildAt(i).measure(MeasureSpec.makeMeasureSpec(Math.max(1,cw),MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(Math.max(1,ch),MeasureSpec.EXACTLY));}}
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){int w=getMeasuredWidth()-getPaddingLeft()-getPaddingRight(),h=getMeasuredHeight()-getPaddingTop()-getPaddingBottom();MonitorGeometry g=geometry(w,h);int x=getPaddingLeft(),y=getPaddingTop();
        for(int i=0;i<getChildCount();i++){View v=getChildAt(i);int left=i==0?0:i==1?g.left:i==3||i==5?w-v.getMeasuredWidth():0;int top=i==0?0:i==1?g.top:i>=4?h-v.getMeasuredHeight():0;if(i==4&&inset){int[] box=FocusInset.bounds(w,h,g.left,g.bottom,dp(120),dp(48),dp(4));if(box!=null)top=Math.max(0,box[1]-v.getMeasuredHeight()-dp(4));}v.layout(x+left,y+top,x+left+v.getMeasuredWidth(),y+top+v.getMeasuredHeight());}}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
