package art.photoui.companion;
import java.util.Arrays;
/** Export the actual shared model for a labelled layout illustration, not an Android screenshot. */
public final class LayoutPreview {
    public static void main(String[] args){int aw=Integer.parseInt(args[0]),ah=Integer.parseInt(args[1]);MonitorLayout p=new MonitorLayout(1520,720,aw,ah,2,true,true);float[] crop=p.inset==null?null:FocusInset.crop(.5f,.5f,p.inset[2]-p.inset[0],p.video[2]-p.video[0],p.video[3]-p.video[1],2);
        System.out.println("{\"video\":"+Arrays.toString(p.video)+",\"left\":"+Arrays.toString(p.leftTools)+",\"right\":"+Arrays.toString(p.rightTools)+",\"scope\":"+Arrays.toString(p.scope)+",\"inset\":"+Arrays.toString(p.inset)+",\"crop\":"+Arrays.toString(crop)+",\"columns\":"+p.rightColumns+"}");
    }
}
