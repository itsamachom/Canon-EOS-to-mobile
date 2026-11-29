# ประเมินการคืน Canon USB ตรง — 0.13.0

USB ที่กล่าวถึงคือกล้อง USB Mini-B → OTG → มือถือ ไม่ใช่ USB ของ HDMI Capture ที่แอปรองรับอยู่แล้ว ผู้ใช้อนุญาตให้เพิ่มหากไม่ยาก หลังตรวจโค้ดเดิมแล้ว งานนี้มีความซับซ้อนปานกลางถึงสูง จึงไม่รวมในรุ่นปรับ UI นี้ และไม่เพิ่มเมนูเชื่อมต่อที่ยังใช้งานไม่ได้

## หลักฐานจากโค้ดเดิม

ก่อนถอดใน commit e9dbda0 มี Ptp.java, EosCamera.java, EosSessionCleanup.java, PreviewCodec.java และเส้นทาง session ใน MainActivity ตัวอย่างที่ตรวจคือ [EosCamera](https://github.com/itsamachom/Canon-EOS-to-mobile/blob/0779a48/app/src/main/java/art/photoui/companion/EosCamera.java) และ [EosSessionCleanup](https://github.com/itsamachom/Canon-EOS-to-mobile/blob/0779a48/app/src/main/java/art/photoui/companion/EosSessionCleanup.java)

- Live View ใช้ EOS/PTP session และ operation 0x9153 โดยเปิด remote/event mode และเปลี่ยน EVF mode/output ผ่าน 0xd1b1/0xd1b0 ไม่ใช่ passive UVC reader แบบ HDMI
- ต้องคืนค่าที่แอปเป็นผู้เปลี่ยน พร้อมปิด remote/event/session ให้ครบ แม้คำสั่งก่อนหน้าล้มเหลว การคืนในโหมดภาพนิ่งกับวิดีโอต่างกัน
- ต้องคืนตัวถอดรหัส JPEG และรูปแบบภาพระหว่าง REC พร้อมขอบเขตข้อมูล การรับเฟรมล่าสุด การยกเลิก USB และวงจรคืนสิทธิ์กล้อง
- รุ่น 0.9.1 มีรายงานปุ่มถ่าย/REC และการคืนกล้องที่ยังต้องตรวจกับ 600D จริง การมีโค้ด cleanup หรือ host tests ไม่ยืนยันว่าหายแล้ว รุ่นปัจจุบันไม่มี PTP/remote classes อยู่ใน APK

## สิ่งที่ต้องทำก่อนเผยแพร่ USB อีกครั้ง

1. แยก input adapter และ lifecycle ของ Canon PTP ออกจาก HDMI/UVC เลือกเปิดทีละเส้นทางและไม่เริ่มควบคุมกล้องอัตโนมัติ
2. คืน codec และตรวจข้อมูลตัวอย่าง REC โดยไม่เปิดให้คำสั่งแก้หน่วยความจำหรือคำสั่งกล้องนอกขอบเขต
3. ตรวจการคืน remote/event/EVF แบบมีเจ้าของค่า ปุ่มกดต้องกลับมาทำงานเมื่อหยุด ถอดสาย พักแอป หรือเกิดข้อผิดพลาด
4. ทดสอบ 600D จริงก่อน/ระหว่าง/หลัง REC รวมการถอดสายขณะ session ทำงาน และเปิดตรวจไฟล์ที่กล้องบันทึก; แยกผลจาก M50

เอกสารนี้เป็นผลประเมิน ไม่ใช่ฟังก์ชันที่เพิ่มแล้ว ไม่มีการเปลี่ยน firmware หรือคืนโค้ด USB ที่ยังไม่ได้ยืนยันเข้า APK 0.13.0
