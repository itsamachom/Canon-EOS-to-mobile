package art.photoui.companion;
import java.io.*;
import java.util.zip.*;
/** Explicitly requested one-frame diagnostic. No capture unless the user opts in. */
public final class RecSample {
    public static final int MAX_BYTES=2*1024*1024;
    public final byte[] payload;public final String metadata;
    public RecSample(byte[] data,String text){if(data==null||data.length<8||data.length>MAX_BYTES)throw new IllegalArgumentException("ขนาดตัวอย่างไม่ถูกต้อง");payload=data.clone();metadata=text;}
    public void write(OutputStream destination)throws IOException{
        ZipOutputStream zip=new ZipOutputStream(destination);zip.putNextEntry(new ZipEntry("README.txt"));zip.write(("600D 0.5.2 REC diagnostic. Contains one camera preview response, which may contain the scene seen by the camera. Not a recorded video file.\n"+metadata).getBytes("UTF-8"));zip.closeEntry();zip.putNextEntry(new ZipEntry("viewfinder-response.bin"));zip.write(payload);zip.closeEntry();zip.finish();zip.flush();zip.close();
    }
}
