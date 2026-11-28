package art.photoui.companion;
public final class MonitorUiTest {
    public static void main(String[] args){int checks=0;
        String[] names={"P","Tv","Av","M","Bulb"};for(int i=0;i<names.length;i++){if(!names[i].equals(CameraModes.label((long)i)))throw new AssertionError("mode name");checks++;}
        if(!"Video".equals(CameraModes.label(20L))||!CameraModes.label(21L).contains("0015")||!"—".equals(CameraModes.label(null)))throw new AssertionError("reported names, not invented");checks++;
        for(int[] size:new int[][]{{640,360,1},{844,390,1},{1380,720,2},{1920,1080,3},{1024,600,1},{568,320,1}}){int w=size[0],h=size[1],density=size[2];MonitorGeometry g=new MonitorGeometry(w,h,58*density,34*density);
            if(g.left<0||g.top<0||g.right>w||g.bottom>g.footerTop||g.footerTop>h)throw new AssertionError("video bounds");checks++;
            if(g.left<58*density-1||w-g.right<58*density-1)throw new AssertionError("touch rails consume no video");checks++;
            if(Math.abs((g.right-g.left)*2-(g.bottom-g.top)*3)>3)throw new AssertionError("picture aspect");checks++;
            if(h-g.footerTop<34*density-1)throw new AssertionError("footer separate");checks++;
        }
        System.out.println("PASS: "+checks+" mode-label and non-overlap layout assertions (geometry, not Android screenshots)");
    }
}
