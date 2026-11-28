# 600D Monitor — Canon EOS to mobile

> **สถานะล่าสุด:** มีรายงานถ่ายภาพ/กด REC ไม่ได้ทั้ง USB และ HDMI กำลังแยกรุ่นกล้องและผลเมื่อถอดสาย ไม่ถือว่า 0.9.1 แก้การใช้งานกล้องสำเร็จ ขณะตรวจให้ถอดสาย หยุดแอป ปิด–เปิดกล้อง และใช้ **Force HDMI-VGA = OFF** ก่อน คำแนะนำให้ลองเปิดเมนูนี้ก่อนหน้าถูกพักไว้ เนื่องจากซอร์ส ML มีช่วงล็อกปุ่มขณะสลับ HDMI และยังไม่ทราบว่าเกี่ยวกับอาการล่าสุดหรือไม่ [ขั้นตอนแยกอาการ](docs/600D_CAPTURE_RECOVERY_TH.md)


**0.9.1-prototype** ปรับ HDMI เมื่อสัญญาณ/สัดส่วนเปลี่ยน: รองรับขนาด JPEG จริง มีเมนู 4:3/16:9/3:2 และตรวจลายแถบสีแบบเลือกเปิด คง Canon USB และฟังก์ชันเดิม

- **[ดาวน์โหลด ZIP ติดตั้ง: APK + คู่มือ + checksum](downloads/0.9.1/600D-Companion-0.9.1-install.zip?raw=true)**
- [APK โดยตรง](downloads/0.9.1/600D-Companion-0.9.1-prototype.apk?raw=true) / [ซอร์ส ZIP](downloads/0.9.1/600D-Companion-0.9.1-source.zip?raw=true)
- [คู่มือติดตั้ง](docs/INSTALL_TH.md) / [HDMI และความเข้ากันได้](docs/HDMI_CAPTURE_TH.md)
- [สิ่งที่เปลี่ยน](docs/RELEASE_0.9.1.md) / [ผลตรวจและข้อจำกัด](docs/TEST_RESULTS.md)
- [SHA256SUMS](downloads/0.9.1/SHA256SUMS) / [BUILD_INFO](downloads/0.9.1/BUILD_INFO.json)

Android 8+ แนวนอน ARM 32/64 บิตหรือ x86_64 ใช้ app ID และกุญแจ prototype เดิม versionCode 13 ติดตั้งบนมือถือ ไม่ใช่ firmware กล้อง ไม่ต้อง root **ยังไม่ได้ลอง 0.9.1 บน Android/กล้อง/Capture จริงหรือ emulator**

## ผลทดสอบผู้ใช้และวิธีลอง 600D

**ผลเทียบล่าสุด:** ผู้ใช้ยืนยันถอด HDMI แล้ว 600D เปิด Live View และถ่ายนิ่งได้ปกติ แต่เสียบ HDMI อย่างเดียวทำไม่ได้ 0.9.1 ยังไม่แก้การถ่ายนิ่งขณะเสียบ HDMI [รายละเอียดและขอบเขตข้อสรุป](docs/600D_HDMI_FINDINGS_TH.md)

ผู้ใช้รายงาน M50 ผ่าน HDMI บน **0.9.0** ทำงานดี ส่วน 600D มีแถบสีสลับ ภาพยืดช่วง REC และภาพนิ่งไม่ขึ้น LV ข้อมูลนี้เป็นผลผู้ใช้ของรุ่นก่อน ไม่ใช่ผลทดสอบ 0.9.1 โดยผู้พัฒนา

- ระหว่างตรวจอาการล่าสุดให้ **Force HDMI-VGA = OFF** เอกสาร ML ระบุประโยชน์การลดการเปลี่ยนสัญญาณ แต่ซอร์สมีช่วงล็อกปุ่มระหว่างเปลี่ยน HDMI ยังไม่ทราบว่าเกี่ยวกับอาการผู้ใช้หรือไม่ จึงพักคำแนะนำให้เปิดไว้ก่อน
- ภาพยืด: **กดค้างไอคอนตาราง → เลือก 4:3** แล้วเทียบวัตถุจริง เลือกกลับตามภาพรับหรือสัดส่วนอื่นหากไม่ตรง ไม่สลับตาม REC อัตโนมัติเพราะไม่มีข้อมูลนั้น
- แถบสี: เลือกตรวจลายแถบสีของ Capture ในแสดงผลได้ ปิดตั้งแต่เริ่ม เมื่อเปิดจะแสดงหน้ารอแทนลายที่ตรงและรอสามเฟรมปกติก่อนกลับ ไม่แช่ภาพเก่าเป็นภาพสด การพบลายไม่พิสูจน์ว่า HDMI หลุดและไม่ใช่การซ่อมสัญญาณ
- ขนาด “ภาพรับ” แสดงจาก JPEG ที่ถอดได้จริง แยกจากขนาด/เฟรมเรตที่ตกลงกับ Capture แม้ USB ยัง 1280×720 ก็ไม่ได้พิสูจน์ HDMI source ยังเป็น HD
- ภาพนิ่งยังไม่ถือว่าแก้แล้ว: ตรวจ Canon Live View shoot. = Enable และเทียบเมื่อถอด HDMI แอปไม่ส่ง LV/ชัตเตอร์ไปกล้องผ่าน UVC จึงปลดล็อกกล้องทางนี้ไม่ได้ หากถอด HDMI แล้วใช้ได้ต้องตรวจพฤติกรรมกล้อง/ML ต่อ
- M50 เริ่มด้วยสัดส่วนตามภาพรับและตรวจลายแถบสีปิด ไม่จำเป็นต้องใช้ค่าตาม 600D

## เลือกการเชื่อมต่อ

| ทางรับภาพ | ต่ออย่างไร | ขอบเขต |
|---|---|---|
| Canon USB (PTP) | 600D → USB Mini-B → OTG → Android | เฉพาะ 600D/T3i/Kiss X5, เป้ารับ 12 fps, อ่านค่าที่ Canon ส่ง |
| HDMI Capture (UVC) | กล้อง → HDMI → Capture → OTG → Android | ไม่ผูกยี่ห้อกล้อง แต่ HDMI/Capture/มือถือทั้งหมดต้องรองรับกัน |

600D ส่งภาพ Live View ออก HDMI ได้ ไม่ได้มีเฉพาะ Play กล้องอาจลดรายละเอียดหรือเปลี่ยนสัญญาณเมื่อเริ่ม REC และ LCD หลังกล้องอาจดับตามพฤติกรรมการใช้จอนอก

**แสดงผล → แหล่งภาพ** เลือกอัตโนมัติ / Canon USB / HDMI Capture อัตโนมัติเลือก Capture ก่อนถ้ามีเสียบอยู่ ไม่เปิด PTP และ UVC พร้อมกัน

## HDMI Capture

- UVC MJPEG/YUY2 แบบ bulk/isochronous ผ่าน USB fd ที่ Android ให้สิทธิ์ ไม่ใช่สายแปลง USB→HDMI Output
- เลือกจากโหมดที่ Capture ประกาศจริง ใกล้ 1280×720 และ 30 fps; ตัวเลือกลดแบนด์วิดท์เลือกใกล้ 640×480 ใช้เมื่อเชื่อมต่อครั้งถัดไป สูงสุด 1920×1080
- ยอมรับขนาด MJPEG ที่ถอดได้จริงซึ่งอาจเปลี่ยนเมื่อ HDMI เปลี่ยนสัญญาณ โดยยังจำกัด 1920×1080; raw YUY2 ต้องมีขนาดตรงตามโหมดที่ตกลง ไม่เดาการจัดไบต์ใหม่
- ไม่จำกัด 12 fps แบบ Canon PTP แต่ไม่รับรอง fps จริง/ดีเลย์ ต้องวัดกับฮาร์ดแวร์
- มีหนึ่งเฟรมรอและหนึ่งเฟรมที่กำลังแสดง ไม่สะสมคิว; MJPEG เติม Huffman table เมื่อขาดเท่านั้น, YUY2 แปลงสีตามรูปแบบ UVC ซึ่งต่างจาก Canon signed UYVY
- ภาพขาด 3 วินาทีล้างฉากเก่า ลองเริ่ม stream ใหม่ได้อีก 2 ครั้ง แล้วให้ผู้ใช้ตรวจสาย/เชื่อมต่อใหม่ หาก Capture สร้างภาพดำ/No signal เอง แอปแยกจากฉากจริงไม่ได้
- ขอ Camera runtime permission สำหรับ USB video และสิทธิ์ USB ไม่มี network/storage/audio permission ไม่เปิดกล้องมือถือ ไม่บันทึกเสียงหรือวิดีโอ ไม่อัปโหลดเอง
- ชื่อโหมด/REC/shutter/ISO/WB ไม่ได้เป็นข้อมูลแยก เห็น Canon/ML graphics เฉพาะที่กล้องส่งฝังมากับ HDMI ไม่เดาหรือ OCR
- กล้องอื่นที่ส่ง HDMI ที่ Capture รับได้มีโอกาสใช้ได้โดยไม่เพิ่ม camera driver แต่ยังต้องตรวจทีละชุด ไม่ใช่มี HDMI แล้วรองรับทันทีทุกตัว
- ไม่รองรับ H.264/H.265/NV12/proprietary video หรือ SuperSpeed isoch burst ที่ต้องการเกินขอบเขต packet capacity 3072 bytes

## แก้บั๊ก Canon USB จาก 0.8.0

**REC ค้าง:** D1B8 เป็นปลายทางบันทึก None/SDRAM/Card จึงใช้ยืนยันกำลังอัดไม่ได้ เลิกแสดงจุดแดงจากค่านี้แล้ว ยังไม่มี REC telemetry ที่ยืนยัน จึงให้ตรวจสถานะที่กล้อง ไม่สรุปจากชนิดเฟรมภาพ

**โหมดภาพนิ่งถ่ายไม่ได้หลังคืนกล้อง:** ปรับให้ D1B8=Card ไม่ขวางการลงกระจกในโหมดภาพนิ่งที่ทราบแน่ ขอ TFT+PC แทน PC-only สำหรับ photo preview, ปลด UI lock เมื่อกล้องประกาศรองรับ และคืนปลายทางลงการ์ดเฉพาะค่าที่กล้องประกาศเมื่อพบว่าอยู่ host SDRAM ไม่เดาเลขการ์ด

ปุ่ม **ถ่ายที่กล้อง** (เดิม “คืนกล้อง”) ปิด photo EVF → remote reset 0→1 เพื่อคืนจอ → ปิด events/session และปล่อย USB interface ทำ cleanup ขั้นต่อไปแม้บางขั้นผิดพลาด ไม่ทำขั้นตอน photo reset ใน Video/unknown mode การพักแอปก็คืนกล้องภาพนิ่ง ไม่แย่ง Live View กลับเอง

**ยังไม่ยืนยันกับกล้องจริงว่าถ่ายได้โดยไม่ถอดสาย** ถ้ายังล็อกให้ถอด USB ก่อนถ่าย การถ่ายไปพร้อมรับ USB Live View ไม่รับรอง ส่วน HDMI ไม่เปิด remote session ไปยังกล้องจึงเลี่ยงปัญหา PTP กลุ่มนี้ได้ แต่ยังมีข้อจำกัด HDMI ของกล้อง

## หน้ามอนิเตอร์

ข้อมูลอยู่ซ้ายเลื่อนได้ ปุ่มไอคอนขวาแยกจากภาพ ไม่มี footer บังฉาก รักษาสัดส่วน 3:2/4:3/16:9 ตามภาพรับ Peaking, Histogram และตารางเปิด/ปิดได้ สถิติ USB/รับ/ส่งจอเป็นทางเลือกปิดตั้งแต่เริ่ม กดค้างสถิติหรือคัดลอกสถานะ HDMI ในแสดงผลเพื่อส่งข้อความวินิจฉัย

Peaking ใช้หลัก Laplacian/กรองขอบใหญ่/เกณฑ์ปรับตามภาพที่ศึกษา ML แต่เขียนใหม่ ไม่ใช่ overlay จาก ML โดยตรง ปรับจุด 1×1/2×2/3×3 และความหนาแน่นได้ แนะนำ 2×2 / 0.5% / กรองขอบใหญ่เปิด [วิธีและที่มา](docs/PEAKING_METHOD_TH.md) ไม่ใช่หลักฐานยืนยันโฟกัสคม หากกล้องส่ง Peaking ติด HDMI มาอยู่แล้วควรเลือกใช้เพียงชุดเดียว

Canon USB ยังคง decoder signed UYVY 720×480 ที่ตรวจด้วย REC ส่วนตัวสองชุด [รายละเอียด](docs/REAL_REC_DECODER.md) ค่ากล้องอ่านผ่าน PTP: shutter/Av/ISO ที่ไม่ส่งขึ้น —, Auto ไม่ใช่ actual ISO ชื่อเลนส์ไม่ใช่ระยะซูม พื้นที่ SD อ่านทุก ~10 วินาที แบตเป็น enum โดยประมาณ ไม่มีนาฬิกามือถือหรือเวลาบันทึกคงเหลือที่เดาขึ้นมา ไม่มี ML telemetry/screen sender ใน firmware

## บิลด์และตรวจ

Linux x86_64, Java 21+, Python 3.9+, g++, Android API35/build-tools35.0.0/ECJ3.39.0, **NDK r27c** (ดาวน์โหลดทางการ ~664 MB ตรวจ SHA256), Pillow สำหรับ independent JPEG host test ไม่มี Gradle/AndroidX/WebView/libuvc/libusb dependency

```sh
python3 tools/setup-tools.py build/toolchain
python3 tools/setup-ndk.py build/toolchain
python3 -m pip install -r tests/requirements.txt
bash test.sh
bash build-android.sh
python3 tests/inspect-apk.py
```

กำหนด TOOLCHAIN/NDK_ROOT เพื่อใช้ tools ที่มีอยู่ได้ ผลลัพธ์ `build/600D-Companion-0.9.1-prototype.apk` Native ABIs arm64-v8a/armeabi-v7a/x86_64 มี 16 KiB ELF alignment signing key อยู่ build/prototype.keystore ไม่รวมในซอร์ส บิลด์เองใช้ key อื่นจึงอาจลงทับ APK สาธารณะไม่ได้

Host tests ไม่ใช่ Android UI/USB/REC/latency tests ดูข้อจำกัดครบใน TEST_RESULTS ภาพ REC ส่วนตัวและ private key ไม่เผยแพร่ ภาพ JPEG ทดสอบ UVC เป็นภาพสีเรียบสังเคราะห์ 16×16

## ที่มา

PTP/EOS และ UVC transport เขียนใหม่เพื่อ interoperability อ้างอิง USB Video Class, Linux USBFS และ [libgphoto2 ptp2](https://github.com/gphoto/libgphoto2/tree/master/camlibs/ptp2) สำหรับ protocol semantics โดยเฉพาะ Recording Destination และ remote reset/display restoration ไม่รวม implementation ของโครงการเหล่านั้น

ซอร์สโครงการใช้ [MIT](LICENSE); C++ runtime มี [ใบอนุญาตแยก](docs/NATIVE_NOTICES.txt) รวมใน APK/ZIP และเปิดอ่านในเมนูแสดงผลได้ ไม่มี Canon/ML firmware, ROM หรือ cloud keys ไม่ใช่ Canon Camera Connect และไม่ได้รับรองจากผู้ผลิต แยกจาก [EOS_ROM_MLV_Modify](https://github.com/itsamachom/EOS_ROM_MLV_Modify)

[0.9.0 เดิม](downloads/0.9.0/), [0.8.0 เดิม](downloads/0.8.0/) และรุ่นก่อนยังเก็บไว้เพื่ออ้างอิง ไม่แก้ไฟล์ release เก่า
