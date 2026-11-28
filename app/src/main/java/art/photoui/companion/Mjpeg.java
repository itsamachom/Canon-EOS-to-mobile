package art.photoui.companion;
import java.io.IOException;
/** Supply the standard baseline JPEG Huffman tables only when an MJPEG frame omits DHT. */
public final class Mjpeg {
    private static final String STANDARD="ffc4001f0000010501010101010100000000000000000102030405060708090a0bffc400b5100002010303020403050504040000017d01020300041105122131410613516107227114328191a1082342b1c11552d1f02433627282090a161718191a25262728292a3435363738393a434445464748494a535455565758595a636465666768696a737475767778797a838485868788898a92939495969798999aa2a3a4a5a6a7a8a9aab2b3b4b5b6b7b8b9bac2c3c4c5c6c7c8c9cad2d3d4d5d6d7d8d9dae1e2e3e4e5e6e7e8e9eaf1f2f3f4f5f6f7f8f9faffc4001f0100030101010101010101010000000000000102030405060708090a0bffc400b51100020102040403040705040400010277000102031104052131061241510761711322328108144291a1b1c109233352f0156272d10a162434e125f11718191a262728292a35363738393a434445464748494a535455565758595a636465666768696a737475767778797a82838485868788898a92939495969798999aa2a3a4a5a6a7a8a9aab2b3b4b5b6b7b8b9bac2c3c4c5c6c7c8c9cad2d3d4d5d6d7d8d9dae2e3e4e5e6e7e8e9eaf2f3f4f5f6f7f8f9fa";
    private static final byte[] DHT=table();
    private static byte[] table(){byte[] b=new byte[STANDARD.length()/2];for(int i=0;i<b.length;i++)b[i]=(byte)Integer.parseInt(STANDARD.substring(i*2,i*2+2),16);return b;}
    public static byte[] complete(byte[] b)throws IOException{
        if(b==null||b.length<4||b.length>UvcDescriptors.MAX_FRAME||(b[0]&255)!=255||(b[1]&255)!=216)throw new IOException("Invalid MJPEG SOI");boolean huffman=false;
        for(int p=2;p+3<b.length;){if((b[p]&255)!=255)throw new IOException("Invalid MJPEG marker");int marker=b[p+1]&255;if(marker==255){p++;continue;}if(marker==0xd9)break;
            int n=((b[p+2]&255)<<8)|(b[p+3]&255);if(n<2||n>b.length-p-2)throw new IOException("Invalid MJPEG segment");if(marker==0xc4)huffman=true;
            if(marker==0xda){if(huffman)return b;if(b.length>UvcDescriptors.MAX_FRAME-DHT.length)throw new IOException("MJPEG tables exceed limit");byte[] out=new byte[b.length+DHT.length];System.arraycopy(b,0,out,0,p);System.arraycopy(DHT,0,out,p,DHT.length);System.arraycopy(b,p,out,p+DHT.length,b.length-p);return out;}p+=n+2;
        }throw new IOException("MJPEG scan missing");
    }
}
