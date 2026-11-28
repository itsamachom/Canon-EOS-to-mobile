package art.photoui.companion;
/** Display correction only; UVC cannot reveal the HDMI source's pixel aspect or REC state. */
public final class HdmiAspect {
    public static final String[] LABELS={"ตามขนาดภาพที่รับ (ค่าเริ่มต้น)","4:3 · ลองเมื่อ 600D ช่วง REC ภาพกว้างผิดสัดส่วน","16:9","3:2"};
    public static int width(int choice,int actual){return choice==1?4:choice==2?16:choice==3?3:actual;}
    public static int height(int choice,int actual){return choice==1?3:choice==2?9:choice==3?2:actual;}
    public static int choice(int value){return Math.max(0,Math.min(3,value));}
}
