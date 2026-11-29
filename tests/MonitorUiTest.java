package art.photoui.companion;
public final class MonitorUiTest {
    public static void main(String[] args){int checks=0;
        for(int[] size:new int[][]{{640,360,1},{844,390,1},{1380,720,2},{1920,1080,3},{1024,600,1},{568,320,1}})for(int[] ratio:new int[][]{{16,9},{4,3},{3,2}}){int w=size[0],h=size[1],density=size[2];MonitorGeometry g=new MonitorGeometry(w,h,104*density,58*density,0,ratio[0],ratio[1]);
            if(g.left<0||g.top<0||g.right>w||g.bottom>h)throw new AssertionError("video bounds");checks++;
            if(g.left<104*density-1||w-g.right<58*density-1)throw new AssertionError("rails outside video");checks++;
            if(Math.abs((g.right-g.left)*ratio[1]-(g.bottom-g.top)*ratio[0])>ratio[0])throw new AssertionError("source aspect");checks++;
            if(g.footerTop!=h)throw new AssertionError("no footer");checks++;
        }
        for(int zoom:new int[]{1,2,4})for(float x:new float[]{-1,0,.5f,1,2})for(float y:new float[]{-1,0,.5f,1,2}){
            float[] r=PreviewTools.region(zoom,x,y);if(r[0]<0||r[1]<0||r[2]>1||r[3]>1||Math.abs(r[2]-r[0]-1f/zoom)>.00001f)throw new AssertionError("zoom bounded");checks++;
            if(zoom==1&&(r[0]!=0||r[1]!=0||r[2]!=1||r[3]!=1))throw new AssertionError("1x includes entire frame");checks++;
        }
        // Standby/REC-like same-size frames, corrected height: fit all four corners with no crop.
        for(int stretch:new int[]{75,100,125,150})for(int[] ratio:new int[][]{{16,9},{4,3},{3,2}}){
            int aw=ratio[0]*100,ah=ratio[1]*stretch;MonitorGeometry g=new MonitorGeometry(1520,720,208,116,0,aw,ah);
            if(g.left<208||g.right>1404||g.top<0||g.bottom>720||Math.abs((g.right-g.left)/(double)(g.bottom-g.top)-aw/(double)ah)>.02)throw new AssertionError("corrected fit bounds");checks++;
        }
        for(int[] size:new int[][]{{640,360},{844,390},{1380,720},{1920,1080},{1024,600},{568,320}})for(int[] ratio:new int[][]{{16,9},{4,3},{3,2}}){
            int w=size[0],h=size[1],aw=ratio[0],ah=ratio[1];MonitorGeometry full=new MonitorGeometry(w,h,0,0,0,aw,ah),old=new MonitorGeometry(w,h,104,58,0,aw,ah);
            if(full.left<0||full.top<0||full.right>w||full.bottom>h)throw new AssertionError("full screen bounded");checks++;
            if(Math.abs((full.right-full.left)*ah-(full.bottom-full.top)*aw)>aw)throw new AssertionError("full screen aspect");checks++;
            if(full.right-full.left<w-1&&full.bottom-full.top<h-1)throw new AssertionError("must fill one screen axis");checks++;
            if((long)(full.right-full.left)*(full.bottom-full.top)<(long)(old.right-old.left)*(old.bottom-old.top))throw new AssertionError("never smaller than reserved rails");checks++;
        }
        for(int[] size:new int[][]{{640,360},{844,390},{1380,720},{1920,1080},{1024,600},{568,320}})for(int[] ratio:new int[][]{{16,9},{4,3},{3,2},{21,9}}){
            int w=size[0],h=size[1];MonitorGeometry g=new MonitorGeometry(w,h,0,0,0,ratio[0],ratio[1]);int[] box=FocusInset.bounds(w,h,g.left,g.bottom,120,48,4);
            if(box!=null){if(box[0]<0||box[1]<0||box[2]>w||box[3]>h||box[2]-box[0]!=box[3]-box[1])throw new AssertionError("inset square bounds");if(!(box[2]<=g.left||box[1]>=g.bottom))throw new AssertionError("inset covers main image");}
            else if(Math.max(g.left-8,h-g.bottom-8)>=48)throw new AssertionError("missed unused corner");checks++;
            for(float cx:new float[]{0,.5f,1})for(float cy:new float[]{0,.5f,1})for(int z:new int[]{2,4}){float[] crop=FocusInset.crop(cx,cy,48,g.right-g.left,g.bottom-g.top,z);if(crop[0]<0||crop[1]<0||crop[2]>1.00001||crop[3]>1.00001||Math.abs((crop[2]-crop[0])*(g.right-g.left)-(crop[3]-crop[1])*(g.bottom-g.top))>.001)throw new AssertionError("focus crop bounds/corrected geometry");checks++;}
        }
        for(int[] size:new int[][]{{640,360,1},{844,390,1},{1520,720,2},{1920,1080,3},{1520,720,3},{568,320,1}})for(int[] ratio:new int[][]{{16,9},{4,3},{3,2},{21,9}})for(int stretch:new int[]{75,100,125,150})for(int flags=0;flags<4;flags++){
            int w=size[0],h=size[1];MonitorLayout layout=new MonitorLayout(w,h,ratio[0]*100,ratio[1]*stretch,size[2],(flags&1)!=0,(flags&2)!=0);
            MonitorGeometry previous=new MonitorGeometry(w,h,120*size[2],layout.rightTools[2]-layout.rightTools[0],0,ratio[0]*100,ratio[1]*stretch);
            if(layout.video[2]-layout.video[0]<previous.right-previous.left||layout.video[3]-layout.video[1]<previous.bottom-previous.top)throw new AssertionError("compact framing must never shrink default video");checks++;
            int[][] boxes={layout.video,layout.leftTools,layout.rightTools,layout.scope,layout.inset};
            for(int n=0;n<boxes.length;n++){int[] box=boxes[n];if(box==null)continue;if(box[0]<0||box[1]<0||box[2]>w||box[3]>h||box[2]<=box[0]||box[3]<=box[1])throw new AssertionError("fixed layout bounds");checks++;
                for(int m=n+1;m<boxes.length;m++){if(MonitorLayout.intersects(box,boxes[m]))throw new AssertionError("picture, controls, graph, inset must never overlap");checks++;}}
            if(layout.rightTools[3]>h||layout.leftTools[3]-layout.leftTools[1]>168*size[2])throw new AssertionError("compact docks");checks++;
            if(layout.inset!=null)for(int z:new int[]{2,4})for(float x:new float[]{0,.5f,1})for(float y:new float[]{0,.5f,1}){
                int side=layout.inset[2]-layout.inset[0],vw=layout.video[2]-layout.video[0],vh=layout.video[3]-layout.video[1];float[] crop=FocusInset.crop(x,y,side,vw,vh,z);
                if(crop[0]<-.00001||crop[1]<-.00001||crop[2]>1.00001||crop[3]>1.00001||Math.abs(side/((crop[2]-crop[0])*vw)-z)>.001||Math.abs(side/((crop[3]-crop[1])*vh)-z)>.001)throw new AssertionError("inset must magnify the main display by exactly 2x/4x");checks++;
            }
        }
        // Only Android docks are separate layers; video, scope and inset now composite in one canvas snapshot.
        for(int[] size:new int[][]{{1520,720,2},{1920,1080,3},{1520,720,3}})for(int[] a:new int[][]{{16,9},{4,3},{3,2}})for(int[] b:new int[][]{{16,9},{4,3},{3,2}}){
            MonitorLayout before=new MonitorLayout(size[0],size[1],a[0],a[1],size[2],true,true),after=new MonitorLayout(size[0],size[1],b[0],b[1],size[2],true,true);
            if(MonitorLayout.intersects(before.video,after.leftTools)||MonitorLayout.intersects(before.video,after.rightTools)||MonitorLayout.intersects(after.video,before.leftTools)||MonitorLayout.intersects(after.video,before.rightTools))throw new AssertionError("compact docks may not overlap previous/next video");checks++;
        }
        for(int percent=100;percent<=200;percent+=5)for(float x:new float[]{0,.5f,1})for(float y:new float[]{0,.5f,1}){float scale=percent/100f;float[] r=PreviewTools.region(scale,x,y);if(r[0]<-.00001||r[1]<-.00001||r[2]>1.00001||r[3]>1.00001||Math.abs(r[2]-r[0]-1f/scale)>.00001||Math.abs(r[3]-r[1]-1f/scale)>.00001)throw new AssertionError("continuous framing bounds/scale");if(percent==100&&(r[0]!=0||r[1]!=0||r[2]!=1||r[3]!=1))throw new AssertionError("fit restores complete frame");checks++;}
        System.out.println("PASS: "+checks+" HDMI layout assertions (pure geometry, not Android screenshots)");
    }
}
