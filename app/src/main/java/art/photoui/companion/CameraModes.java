package art.photoui.companion;
import java.util.Locale;
/** EOS D105 labels; unrecognised numeric values stay explicit. */
public final class CameraModes {
    public static boolean reported(Long value){return value!=null&&value>=0&&value<65535;}
    public static boolean still(Long value){return value!=null&&((value>=0&&value<=17)||value==19);}
    public static String label(Long value){if(!reported(value))return "—";switch(value.intValue()){
        case 0:return "P";case 1:return "Tv";case 2:return "Av";case 3:return "M";case 4:return "Bulb";case 5:return "A-DEP";case 6:return "DEP";case 7:return "Custom";case 8:return "Lock";case 9:return "Auto";case 10:return "Night Portrait";case 11:return "Sports";case 12:return "Portrait";case 13:return "Landscape";case 14:return "Macro";case 15:return "Flash Off";case 16:return "C2";case 17:return "C3";case 19:return "Creative Auto";case 20:return "Video";default:return String.format(Locale.US,"Mode 0x%04X",value);}}
}
