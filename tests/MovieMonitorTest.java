package art.photoui.companion;
import java.io.*;import java.util.*;
public final class MovieMonitorTest {
    static int tests;static void check(boolean b,String s){if(!b)throw new AssertionError(s);tests++;}
    interface Task{void run()throws Exception;}static void rejects(Task r,String s)throws Exception{boolean failed=false;try{r.run();}catch(IOException|IllegalArgumentException e){failed=true;}check(failed,s);}
    static Ptp.Reply reply(int code,byte[] data){Ptp.Reply r=new Ptp.Reply();r.code=code;r.data=data;return r;}
    static byte[] event(int type,int...args){byte[] b=new byte[8+args.length*4];Ptp.put(b,0,b.length,4);Ptp.put(b,4,type,4);for(int i=0;i<args.length;i++)Ptp.put(b,8+i*4,args[i],4);return b;}
    static byte[] join(byte[]...parts)throws IOException{ByteArrayOutputStream s=new ByteArrayOutputStream();for(byte[] p:parts)s.write(p);return s.toByteArray();}
    static byte[] segment(int type,byte[] jpeg)throws IOException{byte[] header=event(type);Ptp.put(header,0,jpeg.length+8,4);return join(header,jpeg);}
    static final byte[] JPEG={(byte)255,(byte)216,(byte)255,(byte)192,0,8,8,0,2,0,3,1,(byte)255,(byte)217};
    static class Clock implements EosCamera.Clock{long time;public long now(){return time;}public void pause(long n){time+=n;}}
    static class Port implements EosCamera.Port{
        List<String> trace=new ArrayList<String>();Deque<byte[]> events=new ArrayDeque<byte[]>();byte[] payload;int frameCode=Ptp.OK,modeFailure,outputFailure;long frameWork;
        Clock clock;Port(Clock c)throws IOException{clock=c;payload=segment(1,JPEG);}
        public Ptp.Reply call(int op,int...args){trace.add(String.format("%04x",op)+Arrays.toString(args));if(op==0x9116)return reply(Ptp.OK,events.isEmpty()?new byte[0]:events.removeFirst());if(op==0x9153){clock.time+=frameWork;return reply(frameCode,payload);}return reply(Ptp.OK,new byte[0]);}
        public Ptp.Reply set(int p,long value){trace.add(String.format("set:%04x=%d",p,value));if(p==0xd1b1&&modeFailure-->0||p==0xd1b0&&outputFailure-->0)return reply(0x2019,new byte[0]);return reply(Ptp.OK,new byte[0]);}
        int count(String prefix){int n=0;for(String s:trace)if(s.startsWith(prefix))n++;return n;}
    }
    static class Output implements MovieMonitor.Output{int frames,clears;String text="";long at,ms;boolean rec;public void frame(byte[] b,long a,long m){frames++;at=a;ms=m;}public void clear(String t){clears++;text=t;}public void status(boolean r){rec=r;}}
    static class Rig{Clock clock=new Clock();Port port;EosCamera camera;Output out=new Output();MovieMonitor monitor;
        Rig(Long mode)throws IOException{port=new Port(clock);camera=new EosCamera(port,clock,new HashSet<Integer>(Arrays.asList(0x9110,0x9116,0x9153,0x911d)));if(mode!=null)camera.properties.put(0xd105,mode);camera.properties.put(0xd1b0,1L);camera.properties.put(0xd1b1,1L);camera.properties.put(0xd1b8,0L);monitor=new MovieMonitor(camera,clock,out);}
        void mode(int mode)throws IOException{port.events.add(event(0xc189,0xd105,mode));clock.time+=250;monitor.step();}
    }
    public static void main(String[] args)throws Exception{
        for(Long mode:new Long[]{null,0L,1L,2L,3L,4L,19L,21L}){Rig r=new Rig(mode);r.monitor.step();check(r.out.frames==0&&r.port.count("9153")==0,"no reads outside movie "+mode);check(r.port.count("set:")==0,"no EVF start outside movie "+mode);check(r.out.text.contains("รอเฉพาะโหมดวิดีโอ"),"waiting page "+mode);rejects(()->r.camera.startLive(),"direct start guarded "+mode);}
        Rig r=new Rig(20L);r.port.frameWork=30;r.monitor.step();check(r.out.frames==1&&r.camera.live,"movie starts automatically");check(r.out.ms==30&&r.out.at==30,"measure USB time from receipt");check(r.port.count("set:d1b0=2")==1,"enable output only once");
        r.clock.time+=84;r.monitor.step();check(r.out.frames==2&&r.port.count("set:d1b0=2")==1,"continuous movie frames");
        int before=r.port.count("9153");r.mode(3);check(r.port.count("9153")==before&&r.out.frames==2,"mode exit stops frame requests");check(r.out.text.contains("รอเฉพาะโหมดวิดีโอ")&&!r.monitor.streaming(),"mode exit clears video");check(r.camera.properties.get(0xd1b0)==1L,"owned output restored");
        r.mode(20);check(r.out.frames==3&&r.monitor.streaming(),"movie reentry resumes automatically");r.port.events.add(event(0xc189,0xd1b8,4));r.clock.time+=250;r.monitor.step();check(r.out.rec&&r.out.frames==4,"receive while reported REC");
        r.monitor.close();before=r.port.count("9153");r.monitor.step();check(r.port.count("9153")==before,"close prevents future reads");check(r.port.count("set:d1b8")==0,"no REC writes");check(r.port.count("set:d105")==0,"never changes mode dial");
        Rig changed=new Rig(20L);changed.port.events.add(new byte[0]);changed.port.events.add(event(0xc189,0xd105,3));changed.monitor.step();check(changed.port.count("set:")==0&&changed.port.count("9153")==0,"mode changed in start property read is rechecked");
        Rig pending=new Rig(20L);pending.port.frameCode=0xa102;check(pending.monitor.step()==30&&pending.out.frames==0,"not-ready backs off without fake frames");pending.clock.time+=1800;pending.monitor.step();check(pending.out.text.contains("ภาพค้าง"),"stale frame explicitly clears");pending.port.frameCode=Ptp.OK;pending.monitor.step();check(pending.out.frames==1,"frame recovery after stale");
        Rig raw=new Rig(20L);raw.port.payload=segment(9,new byte[16]);raw.monitor.step();check(raw.out.frames==0&&raw.out.text.contains("ไม่ใช่ JPEG"),"non-JPEG segment blocked");before=raw.port.count("9153");raw.clock.time+=2000;raw.monitor.step();check(raw.port.count("9153")==before,"unsupported format does not busy-loop");raw.mode(3);raw.port.payload=segment(11,JPEG);raw.mode(20);check(raw.out.frames==1,"explicit movie reentry retries format");
        for(int type:new int[]{1,9,11}){Rig jpeg=new Rig(20L);jpeg.port.payload=segment(type,JPEG);jpeg.monitor.step();check(jpeg.out.frames==1,"JPEG segment "+type);}
        Rig metadata=new Rig(20L);metadata.port.payload=join(segment(17,new byte[8]),segment(1,JPEG));metadata.monitor.step();check(metadata.out.frames==1,"metadata before JPEG");
        Rig bad=new Rig(20L);bad.port.payload=new byte[8];rejects(()->bad.monitor.step(),"malformed segment rejected");
        Rig shortEvent=new Rig(20L);rejects(()->shortEvent.camera.events(event(0xc18b)),"short status rejected");
        Rig recording=new Rig(20L);recording.camera.properties.put(0xd1b1,0L);recording.camera.properties.put(0xd1b8,4L);recording.monitor.step();check(recording.port.count("set:d1b1")==0&&recording.out.frames==0,"never turn on EVF mode during REC");
        Rig owned=new Rig(20L);owned.camera.properties.put(0xd1b1,0L);owned.monitor.step();owned.camera.properties.put(0xd1b8,4L);owned.monitor.close();check(owned.camera.properties.get(0xd1b1)==1L,"never disable EVF while REC");
        Rig external=new Rig(20L);external.monitor.step();external.camera.properties.put(0xd1b0,4L);external.monitor.close();check(external.camera.properties.get(0xd1b0)==4L,"external EVF output preserved");
        Rig rollback=new Rig(20L);rollback.camera.properties.put(0xd1b1,0L);rollback.port.outputFailure=1;rollback.monitor.step();check(!rollback.camera.live&&rollback.out.frames==0,"partial start rejected with no video");
        int[] size=JpegBounds.dimensions(JPEG);check(size[0]==3&&size[1]==2,"JPEG SOF bounds");rejects(()->JpegBounds.dimensions(new byte[5]),"invalid JPEG bounded");byte[] tooBig=JPEG.clone();tooBig[7]=127;tooBig[8]=(byte)255;tooBig[9]=127;tooBig[10]=(byte)255;rejects(()->JpegBounds.dimensions(tooBig),"oversized JPEG dimensions rejected");
        check(MovieMonitor.delay(10,0)==74&&MovieMonitor.delay(100,0)==1,"work included in 12 fps frame budget");check(MovieMonitor.delay(1,200)==200,"waiting delay retained");
        FrameSlot slot=new FrameSlot();long epoch=slot.begin();for(int i=0;i<1000;i++)slot.offer(new byte[]{(byte)i},i,2,epoch);FrameSlot.Frame latest=slot.take();check(latest.receivedAt==999&&!slot.hasFrame(),"slow renderer receives newest of 1000 pending frames only");slot.offer(JPEG,1,2,epoch);FrameSlot.Frame inFlight=slot.take();slot.clear();check(!slot.current(inFlight.epoch)&&slot.take()==null,"clear invalidates already decoded old frame");long next=slot.begin();slot.offer(JPEG,1,2,epoch);check(!slot.hasFrame(),"prior stream cannot populate new session");slot.offer(new byte[2*1024*1024+1],1,2,next);check(!slot.hasFrame(),"oversize pending JPEG bounded");slot.offer(JPEG,2,3,next);check(slot.take().jpeg==JPEG,"immutable JPEG bytes passed without another copy");
        int w=32,h=24;int[] pixels=new int[w*h],lum=new int[w*h],bins=new int[128],marks=new int[w*h];
        for(int color:new int[]{0xff000000,0xffffffff,0xffff0000,0xff00ff00,0xff0000ff}){Arrays.fill(pixels,color);MonitorAnalysis.compute(pixels,w,h,true,lum,bins,marks);int total=0,edges=0;for(int b:bins)total+=b;for(int m:marks)if(m!=0)edges++;check(total==w*h&&edges==0,"flat JPEG histogram and no edges "+color);}
        for(int y=0;y<h;y++)for(int x=0;x<w;x++)pixels[y*w+x]=x<16?0xff000000:0xffffffff;MonitorAnalysis.compute(pixels,w,h,true,lum,bins,marks);check(bins[0]==384&&bins[127]==384,"black/white histogram bins");int edges=0;for(int c:marks)if(c!=0)edges++;check(edges==44&&marks[12*w+15]!=0&&marks[12*w+10]==0,"localized peaking edges");MonitorAnalysis.compute(pixels,w,h,false,lum,bins,marks);check(marks[12*w+15]==0,"peaking off clears mask");rejects(()->MonitorAnalysis.compute(pixels,321,h,true,lum,bins,marks),"analysis dimensions bounded");
        System.out.println("PASS: "+tests+" movie-only, EVF, latest-frame, JPEG and optional-analysis assertions (mock protocol; not device FPS)");
    }
}
