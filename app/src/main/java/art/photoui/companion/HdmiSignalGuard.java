package art.photoui.companion;
/** Opt-in recognition of a full eight-colour test pattern. Not proof of HDMI signal loss. */
public final class HdmiSignalGuard {
    private boolean waiting;private int good;
    public void reset(){waiting=false;good=0;}
    public boolean present(boolean bars){if(bars){waiting=true;good=0;return false;}if(waiting&&++good<3)return false;waiting=false;good=0;return true;}
    public static boolean bars(int[] rows,int width){
        if(width<32||width>1920||rows==null||rows.length<width*3)return false;
        for(int y=0;y<3;y++)for(int bar=0;bar<8;bar++)for(int delta=-1;delta<=1;delta++){
            int x=(2*bar+1)*width/16+delta*Math.max(1,width/64),c=rows[y*width+x],r=(c>>16)&255,g=(c>>8)&255,b=c&255;
            boolean ok=bar==0?r>=170&&g>=170&&b>=170:bar==1?r>=150&&g>=150&&b<=95:bar==2?r<=95&&g>=150&&b>=150:bar==3?r<=95&&g>=150&&b<=95:bar==4?r>=150&&g<=95&&b>=150:bar==5?r>=150&&g<=95&&b<=95:bar==6?r<=95&&g<=95&&b>=150:r<=75&&g<=75&&b<=75;
            if(!ok)return false;
        }return true;
    }
}
