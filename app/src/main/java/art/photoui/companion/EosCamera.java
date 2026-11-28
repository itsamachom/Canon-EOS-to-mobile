package art.photoui.companion;
import java.io.*;
import java.util.*;

/** EOS state machine, independent of Android for protocol regression testing. */
public final class EosCamera {
    public interface Port{Ptp.Reply call(int op,int...args)throws IOException;Ptp.Reply set(int property,long value)throws IOException;}
    public interface Clock{long now();void pause(long ms)throws IOException;}
    public static final class Notice extends IOException{private static final long serialVersionUID=1L;public Notice(String s){super(s);}}
    public final Map<Integer,Long> properties=new HashMap<Integer,Long>();
    public final Set<Integer> operations;
    private final Port port;
    public int status=-1,lastFrameType;public long stillObjects;
    public boolean sampleRequested;public RecSample sample;
    public String lensName;public long freeCardBytes=-1,freeCardAt=-1;private long nextRefresh,nextStorage;private int refreshCursor;private final Set<Integer> unsupportedReads=new HashSet<Integer>();
    public String frameSummary="ยังไม่มีข้อมูลเฟรม";
    public boolean live,changedMode,changedOutput;
    private Long oldMode,oldOutput;private long ourOutput=2;private final Set<Long> captureDestinations=new HashSet<Long>();
    public EosCamera(Port port,Clock clock,Set<Integer> operations){this.port=port;this.operations=operations;}
    public Ptp.Reply call(int op,int...args)throws IOException{Ptp.Reply r=port.call(op,args);r.requireOK();return r;}
    private void set(int property,long value)throws IOException{Ptp.Reply r=port.set(property,value);r.requireOK();properties.put(property,value);}
    public boolean canLive(){return operations.contains(0x9153)&&operations.contains(0x9110)&&operations.contains(0x9116);}
    public void poll()throws IOException{if(operations.contains(0x9116))events(call(0x9116).data);}
    public void events(byte[] bytes)throws IOException{
        properties.putAll(Ptp.properties(bytes));
        for(int p=0;p<bytes.length;){int n=(int)Ptp.u32(bytes,p);long type=Ptp.u32(bytes,p+4);
            if(type==0xc189&&n>=13&&Ptp.u32(bytes,p+8)==0xd1d8)lensName=CameraFields.ascii(bytes,p+12,p+n);
            if((type==0xc181||type==0xc1a7)&&n>=20){int format=Ptp.u16(bytes,p+16);if(format==0x3801||format==0xb101||format==0xb103)stillObjects++;}
            if(type==0xc18a&&n>=20&&Ptp.u32(bytes,p+8)==0xd11c&&Ptp.u32(bytes,p+12)==3){long count=Ptp.u32(bytes,p+16);if(count>32||count>(n-20)/4)throw new IOException("Capture destination options malformed");captureDestinations.clear();for(int i=0;i<count;i++)captureDestinations.add(Ptp.u32(bytes,p+20+i*4));}
            if(type==0xc18b){if(n<12)throw new IOException("EOS camera status สั้นเกินไป");status=(int)Ptp.u32(bytes,p+8);}
            p+=n;
        }
    }
    public void requestLiveProperties()throws IOException{
        poll();if(operations.contains(0x9127))for(int code:new int[]{0xd105,0xd1b0,0xd1b1,0xd1b8,0xd11c,0xd101,0xd102,0xd103,0xd104,0xd108,0xd109,0xd111,0xd1d8}){
            if(!properties.containsKey(code)){Ptp.Reply r=port.call(0x9127,code);if(r.code==Ptp.OK)poll();}
        }
    }
    public void refreshReadout(long now,boolean card)throws IOException{
        if(operations.contains(0x9127)&&now>=nextRefresh){
            int[] fields={0xd102,0xd101,0xd103,0xd104,0xd108,0xd109,0xd111,0xd1d8};int code=fields[refreshCursor++%fields.length];nextRefresh=now+250;
            if(!unsupportedReads.contains(code)){Ptp.Reply r=port.call(0x9127,code);if(r.code==Ptp.OK)poll();else if(r.code!=0x2019)unsupportedReads.add(code);}
        }
        if(card&&now>=nextStorage&&operations.contains(0x1004)&&operations.contains(0x1005)){
            nextStorage=now+10000;Ptp.Reply ids=port.call(0x1004);if(ids.code==Ptp.OK){long[] values=CameraFields.storageIds(ids.data);if(values.length>0){long selected=properties.containsKey(0xd11e)?properties.get(0xd11e):values[0];boolean present=false;for(long id:values)if(id==selected)present=true;if(!present)selected=values[0];Ptp.Reply info=port.call(0x1005,(int)selected);if(info.code==Ptp.OK){freeCardBytes=CameraFields.freeBytes(info.data);freeCardAt=now;}}}
        }
    }
    /** D1B8 is a recording DESTINATION (None/SDRAM/Card), not a reliable REC flag. */
    public Boolean recordingState(){return null;}
    public boolean recording(){return Boolean.TRUE.equals(recordingState());}
    public boolean movieMayBeRecording(){return movie()&&!Long.valueOf(0).equals(properties.get(0xd1b8));}
    public boolean previewMode(){return CameraModes.reported(properties.get(0xd105));}
    public boolean movie(){return Long.valueOf(20).equals(properties.get(0xd105));}
    public void startLive()throws IOException{
        if(!previewMode())throw new Notice("รออ่านโหมดกล้องก่อนเปิด Live View");
        if(live)return;if(!canLive())throw new Notice("กล้องไม่ประกาศรองรับ USB Live View");requestLiveProperties();
        if(!previewMode())throw new Notice("รออ่านโหมดกล้องก่อนเปิด Live View");
        oldMode=properties.get(0xd1b1);oldOutput=properties.get(0xd1b0);
        if(oldMode==null||oldOutput==null)throw new Notice("ยังอ่านสถานะ Live View ไม่ได้ เปิด Live View บนกล้องแล้วลองใหม่");
        try{
            if(CameraModes.still(properties.get(0xd105))){restoreCardDestination();if(operations.contains(0x911c))call(0x911c);}
            if(oldMode!=1){
                if(movieMayBeRecording())throw new Notice("ยังยืนยันสถานะบันทึกไม่ได้ · เปิด Live View ที่กล้องก่อนเริ่มมอนิเตอร์");
                try{set(0xd1b1,1);changedMode=true;}
                catch(Ptp.Rejected e){if(e.code!=0x2019||!Long.valueOf(20).equals(properties.get(0xd105)))throw e;}
            }
            ourOutput=CameraModes.still(properties.get(0xd105))?3:2;
            if(oldOutput!=ourOutput){try{set(0xd1b0,ourOutput);}catch(Ptp.Rejected e){if(ourOutput!=3||(e.code!=0x201c&&e.code!=0x200a))throw e;ourOutput=2;set(0xd1b0,ourOutput);}changedOutput=true;}live=true;poll();
        }catch(IOException e){try{stopLive();}catch(IOException cleanup){e.addSuppressed(cleanup);}throw e;}
    }
    public void stopLive()throws IOException{
        if(!live&&!changedMode&&!changedOutput)return;
        live=false;IOException error=null;
        try{poll();}catch(IOException e){error=e;}
        if(changedOutput)try{if(Long.valueOf(ourOutput).equals(properties.get(0xd1b0)))set(0xd1b0,oldOutput);changedOutput=false;}catch(IOException e){if(error==null)error=e;else error.addSuppressed(e);}
        // Do not turn off EVF mode during a movie recording or in movie mode.
        if(error==null&&changedMode&&CameraModes.still(properties.get(0xd105)))try{
            if(Long.valueOf(1).equals(properties.get(0xd1b1)))set(0xd1b1,oldMode);changedMode=false;
        }catch(IOException e){error=e;}
        // Relinquish unsafe deferred mode restoration rather than changing a later user session.
        if(error==null)changedMode=false;
        if(error!=null)throw error;
    }
    public void returnStillControls()throws IOException{
        poll();Long mode=properties.get(0xd105);
        if(CameraModes.still(mode)){if(Long.valueOf(1).equals(properties.get(0xd1b1)))set(0xd1b1,0);restoreCardDestination();}
    }
    private void restoreCardDestination()throws IOException{
        if(!CameraModes.still(properties.get(0xd105)))return;
        if(operations.contains(0x9127)){Ptp.Reply r=port.call(0x9127,0xd11c);if(r.code==Ptp.OK)poll();}
        if(!CameraModes.still(properties.get(0xd105))||!Long.valueOf(4).equals(properties.get(0xd11c)))return;
        // 4 is host SDRAM. Select a real card value only from the camera's advertised enum.
        Long card=captureDestinations.contains(2L)?Long.valueOf(2):captureDestinations.contains(1L)?Long.valueOf(1):null;if(card!=null)set(0xd11c,card);
    }
    public byte[] frame()throws IOException{
        if(!live||!previewMode())return null;
        Ptp.Reply r=port.call(0x9153,0x00200000,0,0);
        if(r.code==0x2019||r.code==0xa102)return null;r.requireOK();
        byte[] b=r.data;boolean unsupported=false;StringBuilder shape=new StringBuilder();int listed=0;
        for(int p=0;p<b.length;){
            if(b.length-p<8)throw new IOException("Live View segment header ขาดหาย");
            long n=Ptp.u32(b,p),type=Ptp.u32(b,p+4);
            if(n<8||n>b.length-p)throw new IOException("Live View segment length ไม่ถูกต้อง");
            if(listed++<8){if(shape.length()>0)shape.append(", ");shape.append(type).append(":").append(n-8);}
            if(type==1||type==9||type==11){
                lastFrameType=(int)type;int start=p+8,end=p+(int)n;
                if(type==9&&end-start==32+720*480*2){byte[] raw=Arrays.copyOfRange(b,start,end);if(PreviewCodec.signedUyvy(raw)){frameSummary="600D signed UYVY 720×480 · "+shape;return raw;}}
                if(end-start>=4&&(b[start]&255)==255&&(b[start+1]&255)==216){
                    int e=end;while(e>start+2&&!((b[e-2]&255)==255&&(b[e-1]&255)==217))e--;
                    if(e>start+2){frameSummary="JPEG · segments "+shape;return Arrays.copyOfRange(b,start,e);}
                }
                // An empty/transitional blob or an unsupported blob need not be the only image in this response.
                if(end>start)unsupported=true;
            }p+=(int)n;
        }
        frameSummary="segments "+(shape.length()==0?"ไม่มี":shape.toString());
        if(unsupported&&sampleRequested){sampleRequested=false;if(b.length<=RecSample.MAX_BYTES)sample=new RecSample(b,"responseBytes="+b.length+"\n"+frameSummary+"\nmode="+properties.get(0xd105)+"\nrecordTargetCode="+properties.get(0xd1b8)+"\nshutterCode="+properties.get(0xd102)+"\napertureCode="+properties.get(0xd101)+"\nisoCode="+properties.get(0xd103)+"\nNo arbitrary memory reads, scripts, shutter or REC commands.\n");}
        if(unsupported)throw new Notice("Live View ไม่มี JPEG ที่รองรับ ("+frameSummary+") · USB ยังเชื่อมต่ออยู่");
        return null;
    }
}
