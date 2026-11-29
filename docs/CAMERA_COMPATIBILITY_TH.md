# ขอบเขต 0.10.0: HDMI วิดีโออย่างเดียว

ตั้งแต่ 0.10.0 ถอด Canon USB PTP/ภาพนิ่งออกจาก APK และพักการขยายส่วนนั้น เหลือ UVC Capture สำหรับงานวิดีโอ ยังต้องทดสอบ REC จริงกับกล้องแต่ละชุด [ขั้นตอนผ่านงานวิดีโอ](VIDEO_VALIDATION_TH.md) ข้อมูล USB PTP และผลรุ่นเก่าด้านล่างเก็บเป็นประวัติ ไม่ใช่การรองรับใน APK ปัจจุบัน

# การขยายไปยัง M50 และ E-M10 Mark III

## ผลผู้ใช้ล่าสุด: HDMI Capture

ตั้งแต่ 0.9.0 มี UVC backend แล้ว แยกจาก USB PTP ของกล้อง:

| กล้อง | ผลที่ผู้ใช้รายงาน | ขอบเขต |
|---|---|---|
| Canon M50 | HDMI บน 0.9.0 ทำงานดีทุกระบบที่ลอง | ไม่ใช่การยืนยัน M50 USB PTP และไม่ใช่ผลทดสอบ 0.9.1 |
| Canon 600D + ML | วิดีโอ/ML overlay ออก HDMI แต่กระพริบ/แถบสี ช่วง REC สัดส่วนเปลี่ยน ภาพนิ่งเป็นหน้าตั้งค่าและกด LV ไม่ขึ้นแม้ HDMI อย่างเดียว | 0.9.1 เพิ่มแก้สัดส่วน/รับ JPEG ขนาดเปลี่ยน/ตรวจลายแถบสีแบบเลือกเปิด ยังไม่แก้หรือยืนยัน photo shutter ผ่าน HDMI |
| Olympus E-M10 III | ยังไม่มีผลทดลอง HDMI ของผู้ใช้ | ต้องทดสอบกล้อง → Capture → Android จริง ไม่เหมารวมจากการมี HDMI |

**ผลเทียบเพิ่ม:** ถอด HDMI แล้ว 600D กด LV และชัตเตอร์ได้ปกติ ปัญหาปรากฏเมื่อเสียบ HDMI ชุดนี้ ไม่ใช่การยืนยันข้อจำกัดถาวรของรุ่นทั้งหมด [รายละเอียด](600D_HDMI_FINDINGS_TH.md)

[คู่มือ HDMI ปัจจุบัน](HDMI_CAPTURE_TH.md) / [ติดตั้ง 0.9.1](INSTALL_TH.md)

## บันทึกตรวจ USB PTP เดิม


ตรวจข้อมูลวันที่ 28 พฤศจิกายน 2026 ตั้งแต่ 0.5.1 ถึง 0.7.0 ยังจำกัด USB ID 04a9:3218 และชื่อ Canon 600D/T3i/Kiss X5 ไม่ได้เพิ่มการรองรับรุ่นอื่นในบิลด์นี้

| กล้อง | หลักฐานที่ตรวจ | ข้อสรุป |
|---|---|---|
| Canon 600D | ผู้ใช้ยืนยัน preview ก่อน REC แต่รายงาน type 9 non-JPEG เมื่อ REC; โค้ดรองรับ JPEG segments 1/9/11 | ตั้งแต่ 0.6.0 มี decoder signed UYVY 720×480 จากสองไฟล์จริง ผู้ใช้ยืนยัน REC preview แล้ว; รูปแบบอื่นและการเปลี่ยนโหมดใน 0.7.0 ยังต้องตรวจบนเครื่อง |
| Canon EOS M50 รุ่นแรก | libgphoto2 ระบุ 04a9:32d2 พร้อม PTP_CAP และ PTP_CAP_PREVIEW | เป็นเป้าพัฒนาต่อที่มีหลักฐาน remote preview; ไม่ได้พิสูจน์ Movie/REC ต่อเนื่อง หรือใช้ APK นี้ได้ทันที |
| Olympus OM-D E-M10 Mark III | ไม่พบ entry รุ่นนี้พร้อม remote-preview ในตาราง ptp2 ที่ตรวจ มี entry E-M1/E-M5 บางรุ่นซึ่งเป็นคนละกล้อง | ยังยืนยัน USB remote Live View ไม่ได้ ไม่สรุปว่าเป็นไปไม่ได้จากการไม่มี entry เพียงอย่างเดียว ต้องตรวจคู่มือและ DeviceInfo จริง |

## ขั้นตอนทำให้รองรับ

1. สร้างโหมดตรวจอุปกรณ์แบบอ่านอย่างเดียวเพื่อบันทึก model, firmware, USB VID/PID, vendor extension, operations และ properties ที่อุปกรณ์ประกาศ ไม่ส่งคำสั่งเปลี่ยนค่า Canon ไป Olympus
2. แยก backend ตามโปรโตคอล: EOS/PTP สำหรับ Canon, Olympus/vendor-specific หากมี remote live view จริง, หรือ UVC สำหรับ HDMI capture ไม่ใช้คำสั่ง/รหัส Movie ของ 600D เหมารวม
3. สำหรับ M50 เพิ่มโปรไฟล์รุ่นและตรวจคำสั่ง/ค่า Movie/REC/exposure/EVF output กับกล้องจริงก่อนเปิด allowlist ต้องทดสอบการเริ่ม/หยุด REC และการคืนค่า ไม่ใช่แก้เพียง USB ID
4. สำหรับ E-M10 III ตรวจว่า USB mode ให้ remote camera control + preview จริงหรือมีเพียงโอนไฟล์ ถ้ามีแต่โอนไฟล์ การเพิ่มฟังก์ชันในแอปอย่างเดียวไม่ทำให้กล้องส่ง Live View
5. หาก USB ไม่รองรับ แต่กล้องส่ง HDMI Live ขณะ REC ได้: ใช้สาย HDMI ที่ตรงพอร์ต → UVC capture → Android OTG และพัฒนา UVC backend ต้องตรวจ Android USB/UVC, format/resolution, bandwidth, power และหน่วงจริง
6. HDMI ไม่รับรอง clean output/ความละเอียด/ภาพต่อเนื่องตอน REC โดยอัตโนมัติ แต่ละรุ่นอาจลดความละเอียด มี overlay หรือหยุด output ต้องตรวจจริง รวมถึง 600D ไม่สมมติว่าจะได้ Full HD clean HDMI
7. ทดสอบก่อน/ระหว่าง/หลัง REC, Movie/โหมดอื่น, pause/resume/unplug, actual received/display rates และ high-speed end-to-end latency แยกตามกล้อง/firmware/ความละเอียด

หากจะเลือกเป้าทำ USB ต่อ แนะนำเริ่ม M50 เพราะมีหลักฐาน preview ใน upstream ส่วน Olympus ต้องยืนยัน capability ก่อนลงทุนทำ backend อาจมีทาง Wi-Fi ผ่านระบบของผู้ผลิต แต่ยังไม่ได้ตรวจ/รับรอง Movie REC ของรุ่นนี้ และไม่ใช่เส้นทาง USB ของแอปปัจจุบัน

## แหล่งข้อมูลและขอบเขต

- [libgphoto2 ptp2/library.c](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/library.c): M50 entry และ Olympus entries, EOS preview handler
- [ptp.h](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/ptp.h): EOS/vendor identifiers
- [config.c](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/config.c): Movie mode and vendor settings

ไฟล์ library.c ที่อ่านจาก upstream ระหว่างตรวจมี SHA256 `41d30b5b8daa545c2370f14b63ef883af2c78382d1e34a9efc63fb4268366891` (master เป็น branch ที่เปลี่ยนได้)
โค้ดอ้างอิงบอกว่า type 9 ใช้ใน Movie และติด MIME raw ในบางเส้นทาง แต่ไม่ได้ให้ pixel layout สำหรับข้อมูลจริงของผู้ใช้ จึงไม่เดาว่าเป็น Bayer/YUV หรือถอดรหัสโดยไม่มีหลักฐาน
หลักฐาน preview จาก library ไม่ใช่ผลทดสอบกล้องของเรา และไม่ใช่คำรับรอง clean HDMI/REC ของผู้ผลิต
