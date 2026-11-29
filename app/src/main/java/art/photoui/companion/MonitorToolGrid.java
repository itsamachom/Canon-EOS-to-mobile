package art.photoui.companion;
import android.content.Context;import android.view.*;
/** Three workflow groups in one column, or two columns on short landscape screens. */
public final class MonitorToolGrid extends ViewGroup {
    private int columns=1;
    public MonitorToolGrid(Context c){super(c);setClipChildren(true);}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    @Override protected void onMeasure(int ws,int hs){int w=MeasureSpec.getSize(ws);columns=w>=dp(96)?2:1;int gap=dp(4),cell=dp(48),cw=Math.max(1,(w-2*gap)/columns),rows=(getChildCount()+columns-1)/columns;setMeasuredDimension(w,rows*cell+2*gap);for(int i=0;i<getChildCount();i++)getChildAt(i).measure(MeasureSpec.makeMeasureSpec(cw,MeasureSpec.EXACTLY),MeasureSpec.makeMeasureSpec(cell,MeasureSpec.EXACTLY));}
    @Override protected void onLayout(boolean changed,int l,int t,int r,int b){int gap=dp(4),cw=Math.max(1,(getWidth()-2*gap)/columns),cell=dp(48);for(int i=0;i<getChildCount();i++){int x=gap+(i%columns)*cw,y=gap+(i/columns)*cell;getChildAt(i).layout(x,y,x+cw,y+cell);}}
}
