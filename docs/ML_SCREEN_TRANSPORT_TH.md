# ภาพเดียวกับจอ ML: ผลตรวจและแนวทางพัฒนา

## สิ่งที่พบจากภาพจริง

- ตอน REC: segment 9 payload 691,232 bytes ไม่ผ่านตัวตรวจ JPEG ของแอป
- 691,232 = 720×480×2 + 32 ได้รับไฟล์จริงแล้วและยืนยัน profile signed UYVY/หัว 32 ไบต์ 720×480 ใน 0.6.0; ไม่ขยายผลไป header/profile อื่น
- จอ ML มี actual shutter/Auto ISO, เวลา/อุณหภูมิ/ชื่อไฟล์/fps/พื้นที่/Histogram และกราฟิกอื่น ซึ่งไม่ได้มากับ Canon JPEG preview โดยอัตโนมัติ
- Peaking เดิมของแอปใช้ first-derivative edge จึงติดขอบคอนทราสต์สูงแม้เบลอ ไม่ใช่หลักฐานว่าเข้าโฟกัส

## สิ่งที่ทำใน 0.5.2

ปรับตัวช่วยของแอปใหม่ด้วยรายละเอียดความถี่สูง ขอบบางและการเลือกจุดแบบเบาบาง (~1%) บนตัวอย่างสูงสุด 640×480 เปิดเองเมื่อต้องการ ยังไม่ใช่ implementation/overlay ML หรือการยืนยันโฟกัส
เพิ่มการเก็บ response หนึ่งชุดโดยผู้ใช้เลือกบันทึกเพื่อยืนยัน decoder ไม่เดาสีจากจำนวนไบต์ และไม่บันทึก/ส่งภาพเอง
0.6.0 เพิ่ม decoder ของ profile จริงนี้แล้ว 0.7.0 คง decoder เดิมและเพิ่ม side-rail/all-mode monitoring

## สิ่งที่ตรวจในซอร์ส ML ที่มีใน workspace

- firmware/src/screenshot.c แยก get_yuv422_vram() และ bmp_vram() แล้ว snapshot/composite เพื่อบันทึก screenshot
- firmware/src/zebra.c มีการวิเคราะห์รายละเอียดความถี่สูงและตัวกรองขอบกว้างสำหรับ focus aid บนภาพฝั่งกล้อง วิธีของ Android เขียนแยก ไม่อ้างว่าเป็นโค้ด ML ที่พอร์ตแล้ว
- firmware/src/ptp-ml.h และ ptp-ml.c มี version, generic memory และ menu commands แต่ยังไม่มี API ส่ง snapshot Live View + overlay แบบสำเร็จรูป
- การมี generic memory command ไม่ใช่ screen API ที่ปลอดภัย ไม่ใช้การเดา address/อ่าน arbitrary memory ในแอป

## ข้อเสนอช่องทาง ML Screen (ยังไม่ implement/ยังไม่แจก firmware)

1. เพิ่มคำสั่ง read-only ใน ML 600D.102 แยกจาก Canon 0x9153 พร้อม capability/version negotiation
2. ส่ง descriptor ที่มี magic/version, frame sequence/timestamp, width/height/stride/pixel format, overlay dimensions/palette/transparency และ bounded payload lengths
3. Snapshot YUV และ BMP overlay จาก API ฝั่งกล้องที่ตรวจสอบ buffer/ขนาดได้ โดยไม่ค้าง recording path; snapshot ล้มเหลวให้คืน busy ไม่ส่ง pointer หรือปล่อยอ่าน memory ทั่วไป
4. ส่งเฉพาะ metadata จริงจาก ML (actual shutter, actual ISO, lens/fps/temperature ฯลฯ ที่ build นั้นรองรับ) แยกจากค่า AE ที่ Canon รายงานว่า Auto
5. Android ตรวจ descriptor/length ก่อน decode แล้ว composite ให้สัมพันธ์กับ sequence เดียวกัน รวมตัวอักษร/Zebra/Histogram/Peaking ที่ ML วาดจริง
6. บีบอัด/delta overlay ตามที่วัดได้ เพราะ YUV 720×480×2 + BMP 720×480 ประมาณ 1 MB/frame ก่อน overhead; 12 fps จะเกิน 12 MB/s และยังมี CPU/USB/REC จึงรับประกันความเร็วไม่ได้ก่อนทดสอบ
7. ทดสอบ pause/mode switch/disconnect/REC/ความร้อน/พื้นที่ RAM และกู้กลับ baseline โดยไม่เพิ่ม memory-write/menu/REC/shutter commands ผ่านโปรโตคอลใหม่

ต้องทำทั้ง ML build ที่ตรงรุ่นและแอป ไม่ใช่ติดตั้ง APK อย่างเดียว ส่วน screenshot ที่บันทึกเป็นไฟล์เป็นหลักฐานว่า composite ได้ ไม่ใช่หลักฐานว่า live mirroring ทำได้ที่ 12 fps ระหว่าง REC
คงฐาน TH2 Full และรายการเมนูเดิมตามข้อกำหนดของโครงการ firmware ไม่ใช้การทดลองนี้แทนแพ็กเกจ firmware ที่กล้องใช้งานอยู่

## งานที่ต้องมีข้อมูลจริงต่อ

ได้รับสองไฟล์แล้วและทำ decoder ใน 0.6.0 แล้ว ขั้นถัดไปของ ML overlay คือเพิ่ม sender ที่มี version/validity/ขนาดข้อมูลชัดเจนในฝั่ง ML และทดสอบค่าจริง/REC/CPU/latency โดยไม่เดา address หรือเพิ่ม arbitrary-memory commands
โค้ด ML ถ้านำมาพอร์ตหรือรวมจริงต้องรักษา license/attribution/GPL ที่เกี่ยวข้อง ไม่เปลี่ยนใบอนุญาตแอปโดยอ้างว่าเป็น ML ในรุ่นนี้
