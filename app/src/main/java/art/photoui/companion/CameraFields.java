package art.photoui.companion;
import java.io.*;import java.util.*;
/** Labels only for known, camera-reported values. Never substitutes phone/card estimates. */
public final class CameraFields {
    public static String whiteBalance(Long v){if(v==null)return null;switch(v.intValue()){case 0:return "WB Auto";case 1:return "WB Daylight";case 2:return "WB Cloudy";case 3:return "WB Tungsten";case 4:return "WB Fluorescent";case 5:return "WB Flash";case 6:return "WB Custom";case 8:return "WB Shade";case 9:return "WB Kelvin";default:return null;}}
    public static String focus(Long v){if(v==null)return null;switch(v.intValue()){case 0:return "AF One Shot";case 1:return "AF Servo";case 2:return "AF AI Focus";case 3:return "MF";default:return null;}}
    public static String battery(Long v){if(v==null)return null;switch(v.intValue()){case 0:return "แบตกล้อง ต่ำ";case 1:return "แบตกล้อง ~50%";case 2:return "แบตกล้อง ~100%";case 4:return "แบตกล้อง ~75%";case 5:return "แบตกล้อง ~25%";default:return null;}}
    public static long u64(byte[] b,int p)throws IOException{long lo=Ptp.u32(b,p),hi=Ptp.u32(b,p+4);return hi>0x7fffffffL?-1:(hi<<32)|lo;}
    public static long freeBytes(byte[] b)throws IOException{if(b.length<26)throw new IOException("StorageInfo ขาดหาย");return u64(b,14);}
    public static long[] storageIds(byte[] b)throws IOException{long n=Ptp.u32(b,0);if(n>16||b.length!=4+n*4)throw new IOException("StorageIDs ไม่ถูกต้อง");long[] ids=new long[(int)n];for(int i=0;i<n;i++)ids[i]=Ptp.u32(b,4+i*4);return ids;}
    public static String capacity(long bytes){return bytes<0?null:String.format(Locale.US,"SD ว่าง %.2f GiB",bytes/1073741824.0);}
    public static String ascii(byte[] b,int start,int end)throws IOException{if(start<0||end>b.length||start>end||end-start>256)throw new IOException("Lens name bounds");int stop=start;while(stop<end&&b[stop]!=0){if((b[stop]&255)<32|| (b[stop]&255)>126)return null;stop++;}return stop>start?new String(b,start,stop-start,"US-ASCII"):null;}
}
