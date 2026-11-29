package art.photoui.companion;
import java.util.Arrays;
public final class AutoAspectTest {
    private static void require(boolean b,String m){if(!b)throw new AssertionError(m);}
    public static void main(String[] args){
        int[] a=new int[64],b=new int[64],unknown=new int[64],black=new int[64];Arrays.fill(unknown,500);Arrays.fill(black,1000);
        for(int y=0;y<64;y++){if(y<6||y>=58)a[y]=1000;if(y<6||y>=48)b[y]=1000;}
        AutoAspect model=new AutoAspect();require(!model.ready(),"uncalibrated disabled");
        model.restore(0,a,1280,720);model.restore(1,b,1280,720);require(model.ready(),"distinct border templates");
        require(model.classify(a,1280,720)==0&&model.classify(b,1280,720)==1,"matching borders");
        require(model.classify(unknown,1280,720)==-1&&model.classify(black,1280,720)==-1,"ambiguous and dark rejection");
        require(model.classify(b,640,480)==-1,"resolution mismatch");
        for(int i=0;i<5;i++)require(model.accept(b,1280,720,i*200,0,true)==-1,"no early switch");
        require(model.accept(b,1280,720,1000,0,true)==1,"six samples required");
        model.resetFlow();for(int i=0;i<4;i++)require(model.accept(b,1280,720,i*200,0,true)==-1,"candidate");
        require(model.accept(unknown,1280,720,800,0,true)==-1,"unknown breaks streak");
        require(model.accept(b,1280,720,1000,0,true)==-1,"fresh streak after unknown");
        require(model.accept(b,1280,720,3000,0,true)==-1,"time gap resets streak");
        for(int i=1;i<=5;i++)require(model.accept(b,1280,720,3000+i*200,0,true)==(i==5?1:-1),"post-gap switch");
        model.resetFlow();for(int i=0;i<8;i++)require(model.accept(b,1280,720,i*200,0,false)==-1,"disabled no switch");
        model.restore(1,a,1280,720);require(!model.ready(),"identical templates rejected");
        AutoAspect learned=new AutoAspect();for(int p=0;p<2;p++){learned.learn(p);for(int i=0;i<12;i++)require(learned.accept(p==0?a:b,1280,720,p*5000+i*200,p,false)==(i==11?10+p:-1),"calibration completion");}
        require(learned.ready(),"learned distinct templates");int[] copy=learned.template(0);copy[0]=0;require(learned.template(0)[0]==1000,"model not mutable externally");
        learned.learn(0);learned.resetFlow();require(!learned.learning(),"source reset cancels learning");
        learned.learn(0);learned.accept(a,1280,720,0,0,false);require(learned.accept(a,640,480,200,0,false)==12&&!learned.learning(),"resolution change aborts learning");
        learned.clear();require(!learned.ready(),"capture change invalidates model");
        int[] rgb=new int[4096];Arrays.fill(rgb,0xff808080);require(AutoAspect.signature(rgb)[0]==0,"bright row signature");Arrays.fill(rgb,0xff000000);require(AutoAspect.signature(rgb)[63]==1000,"dark row signature");
        System.out.println("PASS: experimental border calibration, ambiguity/dark/dimension rejection, temporal hysteresis, disabled/source-reset behavior (synthetic only)");
    }
}
