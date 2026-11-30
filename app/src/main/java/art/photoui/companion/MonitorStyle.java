package art.photoui.companion;
import android.content.*;import android.content.res.ColorStateList;import android.graphics.drawable.*;import android.view.*;import android.app.AlertDialog;import android.widget.*;
/** Shared palette and soft surfaces. Display styling never transforms decoded camera pixels. */
public final class MonitorStyle {
    public static final String[] NAMES={"Mint · เขียวมิ้นต์","Ocean · ฟ้า","Lavender · ม่วง","Amber · อำพัน"};
    private static final int[] ACCENT={0xff79dec7,0xff7eb9ff,0xffc5a2ff,0xffffd084};
    private static final int[] BASE={0xff142b2b,0xff172942,0xff30263f,0xff352b20};
    private final Context context;private final int palette,opacity;
    public MonitorStyle(Context c,int p,int alpha){context=c;palette=Math.max(0,Math.min(3,p));opacity=Math.max(0,Math.min(100,alpha));}
    public int accent(){return ACCENT[palette];}public int base(){return BASE[palette];}public int opacity(){return opacity;}
    private int dp(float n){return Math.round(n*context.getResources().getDisplayMetrics().density);}
    public Context dialogContext(){return new ContextThemeWrapper(context,new int[]{R.style.MonitorDialogMint,R.style.MonitorDialogBlue,R.style.MonitorDialogViolet,R.style.MonitorDialogAmber}[palette]);}
    public static int alpha(int color,int percent){return (color&0xffffff)|(Math.max(0,Math.min(100,percent))*255/100<<24);}
    public GradientDrawable panel(){GradientDrawable bg=new GradientDrawable();bg.setColor(alpha(base(),opacity));bg.setCornerRadius(dp(14));bg.setStroke(dp(1),alpha(accent(),35));return bg;}
    public void button(Button view){view.setTextColor(0xffeef4fa);view.setBackground(new RippleDrawable(ColorStateList.valueOf(alpha(accent(),30)),panel(),null));view.setElevation(dp(1));}
    /** Distinct dark, opaque title band with a stronger lower divider for every app popup. */
    public View header(CharSequence title){
        int dark=0xff000000|(((base()>>16)&255)/2<<16)|(((base()>>8)&255)/2<<8)|((base()&255)/2);
        LinearLayout box=new LinearLayout(dialogContext());box.setOrientation(LinearLayout.VERTICAL);GradientDrawable band=new GradientDrawable();band.setColor(dark);float radius=dp(14);band.setCornerRadii(new float[]{radius,radius,radius,radius,0,0,0,0});box.setBackground(band);
        TextView label=new TextView(box.getContext());label.setText(title);label.setTextColor(0xfff4f7fb);label.setTextSize(20);label.setTypeface(null,android.graphics.Typeface.BOLD);label.setPadding(dp(22),dp(14),dp(22),dp(14));if(android.os.Build.VERSION.SDK_INT>=28)label.setAccessibilityHeading(true);box.addView(label);
        View divider=new View(box.getContext());divider.setBackgroundColor(alpha(accent(),55));box.addView(divider,new LinearLayout.LayoutParams(-1,dp(2)));return box;
    }
    public void dialog(AlertDialog dialog){
        Window w=dialog.getWindow();if(w!=null){w.setBackgroundDrawable(new MonitorStyle(context,palette,100).panel());w.setDimAmount(.25f);int safe=context.getResources().getDisplayMetrics().widthPixels;w.setLayout(Math.max(dp(200),Math.min(dp(420),safe-dp(24))),ViewGroup.LayoutParams.WRAP_CONTENT);}
        for(int key:new int[]{AlertDialog.BUTTON_POSITIVE,AlertDialog.BUTTON_NEGATIVE,AlertDialog.BUTTON_NEUTRAL}){Button button=dialog.getButton(key);if(button!=null)button.setTextColor(accent());}
        ListView list=dialog.getListView();if(list!=null){list.setBackgroundColor(base());list.setPadding(dp(6),dp(4),dp(6),dp(4));list.setDivider(new android.graphics.drawable.ColorDrawable(alpha(accent(),15)));list.setDividerHeight(dp(1));GradientDrawable selected=new GradientDrawable();selected.setColor(alpha(accent(),25));selected.setCornerRadius(dp(10));list.setSelector(selected);}
    }
}
