package art.photoui.companion;
public final class MonitorUiTest {
    public static void main(String[] args){int checks=0;
        for(int[] size:new int[][]{{640,360,1},{844,390,1},{1380,720,2},{1920,1080,3},{1024,600,1},{568,320,1}})for(int[] ratio:new int[][]{{16,9},{4,3},{3,2}}){int w=size[0],h=size[1],density=size[2];MonitorGeometry g=new MonitorGeometry(w,h,104*density,58*density,0,ratio[0],ratio[1]);
            if(g.left<0||g.top<0||g.right>w||g.bottom>h)throw new AssertionError("video bounds");checks++;
            if(g.left<104*density-1||w-g.right<58*density-1)throw new AssertionError("rails outside video");checks++;
            if(Math.abs((g.right-g.left)*ratio[1]-(g.bottom-g.top)*ratio[0])>ratio[0])throw new AssertionError("source aspect");checks++;
            if(g.footerTop!=h)throw new AssertionError("no footer");checks++;
        }
        System.out.println("PASS: "+checks+" HDMI layout assertions (pure geometry, not Android screenshots)");
    }
}
