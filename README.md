# HDMI Video Monitor — Canon EOS to mobile

**0.14.0-prototype** จัดพื้นที่ภาพ/เมนู/กราฟ/กรอบโฟกัสใหม่ไม่ให้ซ้อนกัน เมนูแสดงค้าง ไม่มีปุ่มซ่อนหรือจับเวลาซ่อน ภาพในกรอบขยายจริง 2× เทียบกับภาพหลัก ไม่ใช้เปอร์เซ็นต์พื้นที่ที่อาจย่อภาพลง

- **[ZIP ติดตั้ง: APK + คู่มือ + checksum](downloads/0.14.0/600D-Companion-0.14.0-install.zip?raw=true)**
- [APK](downloads/0.14.0/600D-Companion-0.14.0-prototype.apk?raw=true) / [source ZIP](downloads/0.14.0/600D-Companion-0.14.0-source.zip?raw=true)
- [ติดตั้งและใช้งาน](docs/INSTALL_TH.md) / [สิ่งที่เปลี่ยน](docs/RELEASE_0.14.0.md) / [ผลทดสอบ](docs/TEST_RESULTS.md)
- [SHA256SUMS](downloads/0.14.0/SHA256SUMS) / [BUILD_INFO](downloads/0.14.0/BUILD_INFO.json)

Android 8+ แนวนอน ARM 32/64 บิตหรือ x86_64 ใช้ package/signing key เดิม versionCode 19 ติดตั้งทับได้จากเงื่อนไขลายเซ็น แต่ยังไม่ได้ทดลอง Android installer จริง

## ผังปัจจุบัน

- ซ้ายคอลัมน์เดียว: HDMI / เริ่ม-หยุด / แสดงผล / **A/B** แถบพื้นหลังจบตามความสูงของกลุ่มปุ่ม ไม่มีพื้นหลังยาวทับกราฟหรือกรอบ
- ขวา: Peaking / Zebra / ซูมภาพหลัก / กราฟ / ตาราง / กรอบโฟกัส จอเตี้ยจัดเป็นสองคอลัมน์ให้อัตโนมัติ
- ภาพกล้องย่อพอดีช่องกลางแบบเก็บครบเฟรม เว้นช่องเครื่องมือคงที่ ไม่วางแถบสีทับภาพกล้อง ไม่เปลี่ยนขนาดภาพเมื่อเปิด/ปิดกรอบหรือกราฟ
- กราฟและกรอบ Focus อยู่คนละช่องฝั่งซ้าย ไม่ซ้อนปุ่ม ไม่ซ้อนกัน ไม่ซ้อนภาพหลัก ถ้าจอเตี้ยจนพื้นที่ไม่พอจะพักกรอบ/กราฟ แถบปุ่มยังใช้งานได้
- กรอบ Focus เริ่ม **2× จริงเทียบขนาดบนภาพหลัก** เลือก 4× ได้ แตะ/ลากบนภาพหลักเลือกจุด เมื่ออัปเกรดครั้งแรกจะเลิกใช้โหมด 5/10/20/30% และเริ่มที่ 2× ขนาดหน้าต่างอยู่ในช่องซ้ายคงที่ (ทั่วไปกว้างไม่เกิน 112dp)
- เปลี่ยนสี Mint/Ocean/Lavender/Amber ความทึบ 0/40/65/85/100% และสีพื้นขอบจอได้ สีภาพจากกล้องไม่ถูกย้อมตามธีม

[ผังตัวอย่าง 4:3](docs/images/monitor-layout-0.14.0.png) / [16:9](docs/images/monitor-layout-0.14.0-16x9.png) สร้างจากคลาส MonitorLayout ที่แอปใช้จริงกับภาพสังเคราะห์ **ไม่ใช่ภาพหน้าจอ Android**

## การเชื่อมต่อและตัวช่วย

**กล้อง HDMI → HDMI Input ของ UVC Capture → USB OTG → Android** สำหรับ 600D ใช้ Mini HDMI ชนิด C แอปเริ่มเมื่อแตะเริ่ม ไม่เปิดกล้องมือถือ ไม่สั่ง REC และไม่มี Canon PTP/USB Mini-B ตรง งาน USB ตรงพักไว้ตามคำขอ

- MJPEG/YUY2 แบบ bulk/isochronous ผ่าน USBFS ไม่ต้อง root เลือกใกล้ 720p30 จากโหมดที่ Capture ประกาศ มีลดแบนด์วิดท์ใกล้ 640×480 จำกัด 1920×1080 และ iso packet capacity 3072 bytes ไม่รับ H.264/H.265/NV12 หรือ proprietary video
- เฟรมล่าสุดหนึ่งชุดกับเฟรมที่กำลังแสดง Source tokens กันเฟรมเก่าข้าม session รองรับ JPEG ที่ขนาดเปลี่ยนจริง และ bounded recovery หลัง USB ไม่มีเฟรมครบ
- Peaking / Zebra / Histogram หรือ Waveform / ตารางเลือกเปิดได้ กราฟคำนวณจากภาพเต็มรวมข้อความ ML เป็นค่าพรีวิว ไม่ใช่ RAW หรือ IRE ที่คาลิเบรต
- โปรไฟล์ A/B จำสัดส่วนและความสูงแยกกัน กดค้าง A/B เพื่อตั้งค่า Auto A/B ยังเป็นการทดลองหลังเรียนรู้ขอบภาพ ไม่ใช่ข้อมูล REC จริง และอาจผิดเมื่อฉาก/กราฟิกเปลี่ยน
- ตัวตรวจแถบสีปิดตั้งแต่เริ่ม ถ้าเลือกเปิดจะขึ้นหน้ารอเมื่อลายตรง รอภาพปกติ 3 เฟรม ไม่ซ่อมสัญญาณและอาจตรงกับแผ่นทดสอบจริง
- ขอ CAMERA สำหรับ Android USB video เท่านั้น ไม่มี internet/audio/storage permission ไม่มีอัปโหลดหรือบันทึกวิดีโอในมือถือ

## ข้อจำกัดและเกณฑ์ผ่านจริง

ต้องทดสอบกล้องกด REC ได้เมื่อไม่มีสาย → ได้เมื่อเสียบ HDMI ก่อนเริ่มแอป → ได้ก่อน/ระหว่าง/หลังรับภาพจริงอย่างน้อย 3 รอบ ดู [VIDEO_VALIDATION_TH.md](docs/VIDEO_VALIDATION_TH.md) หากใช้ ML ใช้ Force HDMI-VGA = OFF เป็นฐาน

ผู้ใช้ส่งภาพ 600D/ML ผ่าน HDMI ได้ แต่เคยมีสัดส่วนเปลี่ยนและสัญญาณหลุด ยังไม่รับรองว่า 0.14.0 แก้ปุ่มกล้อง/สัญญาณ/ความหน่วงแล้ว รุ่นนี้ไม่มีผลทดลอง Android/emulator/600D/Capture จริงโดยผู้พัฒนา การทดสอบ geometry/codec/build/signature ไม่แทนผลฮาร์ดแวร์

UVC ไม่ให้โหมด/REC/ISO/shutter/พื้นที่การ์ดเป็นตัวเลขแยก เห็นข้อมูล Canon/ML เฉพาะที่กล้องฝังมากับภาพ ขนาด/เฟรมเรต Capture ไม่ยืนยัน HDMI input หรือไฟล์กล้อง ภาพที่ต้นทางตัดหรือรายละเอียดที่ไม่ได้ส่งมาแอปคืนไม่ได้ Focus 2×/4× ไม่เพิ่มรายละเอียดต้นทาง

## บิลด์และตรวจ

Linux x86_64, Java 21+, Python 3.9+, g++, Android API35/build-tools35.0.0/ECJ3.39.0, NDK r27c และ Pillow

```sh
python3 tools/setup-tools.py build/toolchain
python3 tools/setup-ndk.py build/toolchain
python3 -m pip install -r tests/requirements.txt
bash test.sh
bash build-android.sh
python3 tests/inspect-apk.py
```

กำหนด TOOLCHAIN/NDK_ROOT ได้ ผลลัพธ์ `build/600D-Companion-0.14.0-prototype.apk` กุญแจ `build/prototype.keystore` ไม่แจกในซอร์ส บิลด์เองอาจลงทับ APK สาธารณะไม่ได้ Native สาม ABI มี 16KiB ELF alignment
