# HDMI Video Monitor — Canon EOS to mobile

**0.11.0-prototype** เพิ่ม Zebra, Waveform, ขยายตรวจโฟกัส และโปรไฟล์สัดส่วน A/B เพื่อช่วยแก้ภาพยืดตอน REC โดยยังมุ่งพัฒนา **มอนิเตอร์วิดีโอผ่าน HDMI อย่างเดียว** ตามขอบเขตใหม่ พักภาพนิ่งและ Canon USB ตรงจนกว่างานวิดีโอจะผ่านการใช้งานจริง

- **[ZIP ติดตั้ง: APK + คู่มือ + checksum](downloads/0.11.0/600D-Companion-0.11.0-install.zip?raw=true)**
- [APK](downloads/0.11.0/600D-Companion-0.11.0-prototype.apk?raw=true) / [source ZIP](downloads/0.11.0/600D-Companion-0.11.0-source.zip?raw=true)
- [ติดตั้ง](docs/INSTALL_TH.md) / **[วิธีทดสอบวิดีโอให้ผ่านจริง](docs/VIDEO_VALIDATION_TH.md)**
- [สิ่งที่เปลี่ยน](docs/RELEASE_0.11.0.md) / [ผลทดสอบและข้อจำกัด](docs/TEST_RESULTS.md)
- [SHA256SUMS](downloads/0.11.0/SHA256SUMS) / [BUILD_INFO](downloads/0.11.0/BUILD_INFO.json)

Android 8+ แนวนอน ARM 32/64 บิตหรือ x86_64 ชื่อแอปใหม่ **HDMI Video Monitor** ใช้ app ID/signing key เดิม versionCode 15 ติดตั้งทับได้จากเงื่อนไขลายเซ็น แต่ยังไม่ได้ทดลอง Android installer จริง

## เส้นทางเดียว

**กล้อง HDMI → HDMI Input ของ UVC Capture → USB OTG → Android**

สำหรับ 600D ใช้ Mini HDMI ชนิด C ไม่ใช้ USB Mini-B ของกล้องตรง APK ไม่มี PTP/EOS/remote/EVF/card-destination control หรือ photo workflow อยู่แล้ว ตัวอ่านไบนารีใช้เฉพาะ UVC และจำกัด control requests ให้ VS PROBE/COMMIT

แอปไม่เริ่มรับตอนเปิด แตะ **เริ่ม** แล้วอนุญาต Camera/USB ตั้งกล้องโหมดวิดีโอเองและกด REC ที่กล้อง ปุ่มเริ่ม/หยุดในแอปควบคุมเฉพาะการรับภาพ Capture ไม่มีปุ่ม REC/ถ่ายนิ่ง/ปรับค่าแสง ไม่มี fake REC badge หรือเลขกล้องที่อ่านไม่ได้ และไม่ได้บังคับโหมดกล้องผ่าน HDMI

## ก่อนนับว่าใช้งานสำเร็จ

1. กล้องที่ไม่ต่อสายต้องกด REC และเล่นไฟล์ได้
2. ต่อ HDMI/Capture โดยยังไม่กดเริ่มในแอปแล้ว REC ที่กล้องต้องทำงาน หากติดตั้งแต่ขั้นนี้ให้ตรวจกล้อง/ML/สาย/Capture ต่อ
3. ใช้ **Force HDMI-VGA = OFF** เป็นฐาน เปิดแอปกดเริ่ม รอภาพแล้วลอง REC จริง 3 รอบ รอบละ 5–10 วินาที ตรวจภาพก่อน/ระหว่าง/หลัง และไฟล์ที่กล้องบันทึก
4. ทดสอบพัก/กลับแอป หยุดเอง และถอด/เสียบ Capture โดยภาพเก่าไม่โผล่ข้าม session

**รุ่นนี้ยังไม่ผ่านการทดลองกับ 600D/Android/Capture จริงโดยผู้พัฒนา** ผล host tests ไม่ใช่การยืนยันว่าแก้ REC ไม่ได้แล้ว M50 เคยมีผลผู้ใช้ว่าทำงานดีใน 0.9.0 แต่ไม่ยกมาเป็นผลทดสอบ 0.11.0 รายงานล่าสุด 600D ส่งภาพก่อน/ระหว่าง REC ได้ แต่ภาพยืดและพื้นที่บนล่างต่างกัน; ยังต้องตรวจสัดส่วนและการบันทึกจริงตามเกณฑ์ข้างต้น

## ฟังก์ชันที่เหลือ

- Native SurfaceView, latest-only frame, รับ MJPEG/YUY2 ผ่าน USBFS isochronous/bulk ไม่ต้อง root ไม่ใช้ SDK ผู้ผลิตหรือ libuvc/libusb
- เลือก MJPEG ใกล้ 720p30 จากที่ Capture ประกาศ มีตัวเลือกลดแบนด์วิดท์ใกล้ 640×480 สูงสุด 1920×1080 ไม่รับรอง fps จริง/zero latency ไม่รับ H.264/H.265/NV12/proprietary video หรือ SuperSpeed isoch burst เกิน packet capacity 3072 bytes
- รองรับ JPEG ที่เปลี่ยนขนาดจริงและแก้สัดส่วนตามภาพรับ/4:3/16:9/3:2 ด้วยการกดค้างตาราง ไม่แก้ไฟล์ที่กล้องบันทึกหรือเดาสถานะ REC
- Peaking ตรวจทุกรายละเอียดในภาพวิเคราะห์, Zebra 70/80/90/95/100% ของ luminance พรีวิว, Histogram หรือ Waveform เลือกเปิดได้ กราฟทั้งสองคำนวณทั้งเฟรมรวมข้อความ ML และไม่ใช่ RAW/IRE ที่คาลิเบรต ข้อมูลและปุ่มอยู่ข้างภาพ สถิติรับ/ส่งจอปิดตั้งแต่เริ่ม คัดลอกข้อความสถานะได้ ไม่มีอัปโหลดเอง
- แถบสีตรวจแบบเลือกเปิด: ขึ้นหน้ารอแทนลายที่ตรง รอภาพปกติสามเฟรม ไม่เก็บฉากเก่าให้เหมือนสด อาจตรงกับแผ่นทดสอบจริงและไม่ได้ซ่อมสัญญาณ HDMI
- รีสตาร์ต stream เมื่อไม่มีเฟรมครบสามวินาที ไม่เกินสองครั้งติดกัน เมื่อ USB ส่งเฟรมครบอย่างต่อเนื่องจึงคืนงบสำหรับเหตุการณ์ถัดไป ไม่หมดโอกาสกู้เพราะ REC คนละรอบก่อนหน้า และไม่วนไม่สิ้นสุดเมื่อเสียถาวร
- โปรไฟล์ภาพ **A/B** สลับจากปุ่มซ้าย สัดส่วนและความสูงละเอียด 75–150% จำแยกกัน ไม่เดาสถานะ REC และไม่สั่งกล้อง ทุกสัดส่วนย่อแบบเก็บครบเฟรม ค่าเริ่ม A ตามภาพรับ / B 4:3 เป็นจุดทดลอง ไม่ยืนยันว่าใช้ได้กับ Capture ทุกตัว ถ้ากล้องครอปภาพก่อนส่ง แอปคืนส่วนที่หายไม่ได้
- ปุ่ม **เต็มภาพ → 2× → 4× → เต็มภาพ** แตะ/ลากเลือกบริเวณตรวจโฟกัส เมื่อซูมมีป้ายเตือนบนภาพ สลับ A/B หรือเริ่มเชื่อมต่อใหม่คืน 1× กราฟยังวิเคราะห์ภาพเต็ม ไม่มีการเปลี่ยนภาพที่กล้องบันทึก
- เมนูแยกหมวด ภาพ/Peaking/Zebra/กราฟ/ตาราง/การเชื่อมต่อ แถบเครื่องมือเลื่อนได้เมื่อจอเตี้ย กดค้าง Peaking/Zebra เพื่อตั้งค่า กดค้างปุ่ม A/B หรือตารางเพื่อแก้สัดส่วน
- Source tokens ป้องกันเฟรม/สถานะจาก USB session เก่าโผล่ใน session ใหม่ การหยุดเองยกเลิกคำขอสิทธิ์ที่ค้าง พัก/กลับแอปต่อใหม่ได้เมื่อยังต้องการมอนิเตอร์
- ขอ CAMERA สำหรับ Android USB video เท่านั้น ไม่เปิดกล้องมือถือ ไม่มี internet/storage/audio permission และไม่บันทึกเสียง/วิดีโอในมือถือ

อัปเกรดเป็น HDMI-only ครั้งแรกจะเริ่มสัดส่วนตามภาพรับ ตัวตรวจลายปิด ความละเอียดปกติและสถิติปิด เพื่อใช้ฐานที่ทราบก่อน ไม่ใช้ค่า source/remote ของ Canon เดิม

## ข้อมูลที่ยังอ่านไม่ได้

UVC ให้ภาพจาก Capture ไม่ได้บอกโหมดกล้อง/REC/ISO/shutter/WB/SD เป็นตัวเลขแยก กราฟิก Canon/ML เห็นเฉพาะที่กล้องส่งฝังมา HDMI อาจปิดจอหลังหรือเปลี่ยนรูปแบบเมื่อ REC หากกล้องส่งหน้าเมนู/Play มาแอปก็เห็นหน้านั้น ไม่อ้างว่าตรวจได้ว่าเป็นวิดีโอเท่านั้น

ขนาด USB ที่ตกลงกับ Capture และ “ภาพรับ” จาก JPEG ไม่ยืนยันความละเอียดหรือเฟรมเรต HDMI input/ไฟล์กล้อง สถิติหลังรับ→ส่งจอไม่ใช่ motion-to-photon latency และตัว Peaking ไม่ใช่หลักฐานยืนยันโฟกัส [วิธี Peaking](docs/PEAKING_METHOD_TH.md)

[รายละเอียด HDMI](docs/HDMI_CAPTURE_TH.md) / [บันทึก 600D เดิม](docs/600D_HDMI_FINDINGS_TH.md) เป็นข้อมูลติดตาม งานภาพนิ่งยังไม่อยู่ในรุ่นนี้

## บิลด์

Linux x86_64, Java 21+, Python 3.9+, g++, Android API35/build-tools35.0.0/ECJ3.39.0 และ NDK r27c; Pillow ใช้ใน host JPEG test

```sh
python3 tools/setup-tools.py build/toolchain
python3 tools/setup-ndk.py build/toolchain
python3 -m pip install -r tests/requirements.txt
bash test.sh
bash build-android.sh
python3 tests/inspect-apk.py
```

กำหนด TOOLCHAIN/NDK_ROOT ได้ ผลลัพธ์ `build/600D-Companion-0.11.0-prototype.apk` กุญแจ `build/prototype.keystore` ไม่แจกในซอร์ส บิลด์เองอาจลงทับ APK สาธารณะไม่ได้ Native libraries สาม ABI มี 16 KiB ELF alignment

APK inspection ตรวจว่าคลาส Canon/PTP/photo ไม่มีจริง ไม่ใช่เพียงซ่อนปุ่ม Host tests ครอบคลุม UVC controls/descriptor/codec/recovery/source tokens, analysis/layout และ native packet fuzz/JNI failure cleanup ขอบเขตผลอยู่ใน TEST_RESULTS ไม่มีภาพผู้ใช้ส่วนตัวในซอร์ส

ซอร์สใช้ [MIT](LICENSE); native runtime มี [ใบอนุญาตแยก](docs/NATIVE_NOTICES.txt) รวมใน APK และเปิดอ่านจากเมนูได้ ไม่ใช่ Canon Camera Connect หรือผลิตภัณฑ์รับรองโดย Canon/ML

[0.9.1 เดิม](downloads/0.9.1/) และ source/release ก่อนหน้าเก็บเพื่ออ้างอิง ไม่แก้ APK/ZIP เก่า ประวัติ PTP/ภาพนิ่งดูจาก Git หรือ source ZIP รุ่นนั้นได้
