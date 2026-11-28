# 600D Video Monitor — Canon EOS to mobile

แอป Android **0.5.2-prototype** สำหรับใช้มือถือเป็นจอมอนิเตอร์วิดีโอของ **Canon EOS 600D / Rebel T3i / Kiss X5** ผ่าน USB OTG
เหลือจอเดียวแนวนอน **รับภาพเฉพาะ Movie** หากอยู่โหมดอื่นหรือยังอ่านโหมดไม่ได้ จะแสดง “รอเฉพาะโหมดวิดีโอ”

## ดาวน์โหลด

- **[APK 0.5.2](downloads/0.5.2/600D-Companion-0.5.2-prototype.apk?raw=true)** → Download raw file
- [คู่มือติดตั้งภาษาไทย](docs/INSTALL_TH.md) / [ซอร์สตรงรุ่น](downloads/0.5.2/600D-Companion-0.5.2-source.zip?raw=true)
- [SHA256SUMS](downloads/0.5.2/SHA256SUMS) / [BUILD_INFO](downloads/0.5.2/BUILD_INFO.json)
- [สิ่งที่เปลี่ยน](docs/RELEASE_0.5.2.md) / [หลักฐานทดสอบและข้อจำกัด](docs/TEST_RESULTS.md)

ติดตั้งบนมือถือ Android 8+ ไม่ใช่เฟิร์มแวร์กล้อง ไม่ต้องติดตั้ง ML เพิ่ม
ชื่อแอปเป็น **600D Video Monitor** ใช้ app ID เดิมและกุญแจ prototype เดียวกับ 0.4.0, versionCode 8 สำหรับติดตั้งทับ
**ยังไม่ได้ลอง 0.5.2 บน Android/600D จริงหรือ emulator** ผลทดสอบ host/บิลด์ไม่ยืนยัน fps ดีเลย์ ความแม่นยำโฟกัส หรือการส่งภาพระหว่าง REC

## การทำงานใหม่

1. เปิดแอป ต่อ OTG + USB Mini-B ที่ส่งข้อมูลได้ และอนุญาต USB
2. หมุนกล้องไป **Movie** แอปเริ่มรับภาพอัตโนมัติ ไม่เปลี่ยนโหมดกล้องให้
3. กลับโหมดอื่น: ล้างภาพและหยุดขอเฟรมเมื่ออ่านเหตุการณ์เปลี่ยนโหมด กลับ Movie จะเริ่มรับใหม่
4. ถ่าย/เริ่มและหยุด REC ปรับค่าแสง และโฟกัสที่ตัวกล้อง
5. ปุ่มเชื่อมต่อ/ยกเลิกใช้เริ่มหรือหยุด USB monitor เท่านั้น ไม่ใช่ปุ่มหยุด REC

ตัด gallery, thumbnail, ดาวน์โหลด, สาธิต, หน้าถ่ายภาพ, ปรับค่ากล้อง, เส้นตาราง, ซูม และการนำทางหลายหน้าออกจากแอป
เหลือ **Peaking / Histogram** เป็นตัวช่วยเลือกเปิดได้ โดย **ปิดทั้งคู่ตั้งแต่เริ่ม** เพื่อให้เส้นทางแสดงภาพทำงานน้อยที่สุด

## ลดงานระหว่างกล้องกับจอ

```mermaid
flowchart LR
  USB[USB / EOS JPEG] --> Gate[ตรวจ Movie]
  Gate --> Latest[เก็บเฉพาะเฟรมล่าสุด]
  Latest --> Decode[Android JPEG decode]
  Decode --> Surface[Hardware SurfaceView]
  Gate -->|โหมดอื่น| Wait[ล้างภาพและแสดงหน้ารอ]
```

- เปลี่ยนจาก WebView/JavaScript/canvas เป็น Android SurfaceView โดยตรง ไม่มี local HTTP, Base64, DOM หรือ browser frame ACK
- แยกงาน USB และ decode/draw คนละ thread มี JPEG ค้างรอได้หนึ่งเฟรมกับเฟรมที่กำลัง decode อีกหนึ่งเฟรม ข้าม backlog โดยไม่ฉายซ้ำเฟรมเก่า
- ใช้ bitmap ซ้ำเมื่อ Android อนุญาต, ขอ RGB565 สำหรับภาพพรีวิว, ไม่เขียนดิสก์ระหว่างมอนิเตอร์ (ยกเว้นผู้ใช้เลือกบันทึก diagnostic หนึ่งชุด) และไม่บันทึกวิดีโอในมือถือ
- อัปเดต UI สถานะ 2 ครั้ง/วินาที แทนสร้างงาน UI ทุกเฟรม ตัวนับใช้ atomic และไม่บล็อกงาน USB
- คงเป้ารับ **12 fps** ตามข้อกำหนดก่อนหน้า ไม่มีปุ่มปรับ นับเวลาที่ใช้กับ USB/event ในงบเฟรม ไม่เพิ่มเวลาพัก 84 ms หลังงานทุกครั้ง
- อ่าน event โหมดระหว่างทำงานประมาณทุก 200 ms รวมเวลารอ USB ปัจจุบัน ดังนั้น **ไม่รับรองการตอบสนองภายใน 200 ms** หากกล้อง/สายไม่ตอบ
- เมื่อตรวจพบโหมดอื่น พักแอป ถอดสาย หรือภาพค้าง จะยกเลิกเฟรมในคิวและล้างภาพเดิม การกลับแอปอาจต้องกดเชื่อมต่อใหม่หาก USB cleanup ยังไม่เสร็จ

การลดขั้นตอนเป็นการปรับโครงสร้างซอฟต์แวร์ **ไม่ใช่ผลวัดว่าดีเลย์น้อยกี่ ms** 12 fps ห่างกันประมาณ 83 ms อยู่แล้ว ยังมีเวลาสร้าง JPEG ในกล้อง USB และจอโทรศัพท์ จึงไม่ใช่ zero-latency หรือ hard real-time
ใช้สาย OTG/Mini-B ที่ส่งข้อมูลได้โดยตรง ไม่ใช้ hub หากไม่จำเป็น

## ข้อมูลบนจอ

รับ fps = จำนวน JPEG response, แสดง fps = จำนวนครั้งส่งภาพให้ Surface, ไม่ยืนยันว่าแต่ละ response เป็นภาพเซ็นเซอร์ใหม่
USB ms = เวลาคำขออ่านเฟรม; Decode / Draw และหลังรับ→ส่งจอ ms วัดขั้นตอนในแอป **ไม่ใช่ motion-to-photon latency** และไม่รวมเวลาภายในกล้องก่อนส่ง
การส่ง Surface สำเร็จไม่ได้ยืนยันว่าพิกเซลปรากฏบนจอในเวลานั้นจริง กดค้างบรรทัดสถิติเพื่อคัดลอกสถานะวินิจฉัย
REC แสดงจากสถานะที่กล้องรายงาน ไม่ใช่คำสั่งเริ่มบันทึก
มีแถบ Shutter / รูรับแสง / ISO / EV แบบอ่านอย่างเดียวจาก EOS properties D102/D101/D103/D104 ไม่ใช่ปุ่มปรับค่า
ถ้ากล้องไม่ส่งค่าหรือไม่รู้จักรหัสจะแสดง —; ISO Auto แสดง Auto ไม่สร้างค่า ISO จริงที่ไม่ได้รับจากกล้อง

## Peaking / Histogram

- เปิด Peaking เพื่อเน้นขอบสีแดงด้วย รายละเอียดความถี่สูง/ขอบบางบนภาพ JPEG ที่ย่อไม่เกิน 640×480 ให้ตามเฟรมที่ decode ไม่ใช่ autofocus หรือผลยืนยันโฟกัส
- Histogram เป็น luminance JPEG รวมเป็น 128 แท่ง ก่อนซูม (รุ่นนี้ไม่มีซูม) ไม่ใช่ RAW/RGB หรือข้อมูล clipping ของเซ็นเซอร์
- Histogram อย่างเดียววิเคราะห์ไม่เกิน 5 ครั้ง/วินาที ถ้าเปิด Peaking จะคำนวณตามเฟรม ใช้ buffer ซ้ำและจอง buffer ภาพวิเคราะห์เมื่อเปิดใช้งานครั้งแรก
- เป็นโค้ดเขียนใหม่ในมือถือ ไม่ดึง overlay หรือโค้ดจาก Magic Lantern ปิดได้เพื่อลดภาระ
- Peaking อาจเน้น noise/ลวดลาย หรือพลาดขอบคอนทราสต์ต่ำ ควรตรวจโฟกัสด้วยตา

## การตรวจอาการ REC และหน้าจอ ML

0.5.2 ปรับ Peaking ของแอปให้ขอบบาง จำกัดจุดแดงราว 1% และตัดขอบเบลอกว้าง/นอยส์เล็ก ยังไม่ใช่ Peaking จาก ML และไม่ยืนยันโฟกัสทางแสง
ภาพผู้ใช้แสดง segment 9 payload **691,232 bytes** ซึ่งตรงกับ 720×480×2 + 32 เป็นเพียงเบาะแส ไม่ยืนยัน header/pixel order
เพิ่มปุ่ม **เก็บข้อมูล REC** เพื่อเก็บหนึ่ง response หลังผู้ใช้ยืนยันเท่านั้น แล้วบันทึก ZIP ผ่าน Android document picker (อาจมีภาพที่กล้องเห็น)
ไม่มีการอัปโหลดอัตโนมัติ และไม่ได้เพิ่ม decoder ที่เดารูปแบบจากขนาดอย่างเดียว ดู [คู่มือส่งตัวอย่าง](docs/INSTALL_TH.md)
[แนวทางส่งภาพพร้อม ML overlay](docs/ML_SCREEN_TRANSPORT_TH.md) เป็นแผนพัฒนาฝั่ง ML และแอป ไม่ได้เปิดใช้ใน APK นี้

## ข้อจำกัดสำคัญของ 600D

USB PTP/EOS ไม่ใช่ HDMI/UVC และไม่ส่งหน้าจอ Canon/ML ทั้งจอ รองรับ JPEG ใน segment 1/11 หรือ JPEG-in-9 เท่านั้น
บางรูปแบบวิดีโอ/ระหว่าง REC อาจส่ง segment 9 non-JPEG หรือไม่ส่งเฟรม แอปจะแจ้งว่าไม่รองรับ ไม่มีการสร้างภาพปลอมทดแทน
เมื่อไม่พบ JPEG จะคง USB/EVF เดิม และลดการตรวจรูปแบบเหลือประมาณหนึ่งครั้ง/วินาที กลับแสดงเองเมื่อกล้องส่ง JPEG
ข้าม blob non-JPEG/ว่างเพื่อดูว่ามี JPEG ใน segment ถัดไปหรือไม่ ไม่เขียน output/REC ระหว่างรอรูปแบบ
**ยังไม่มีตัวถอดรหัส payload non-JPEG ของ 600D** ถ้ากล้องส่งเฉพาะรูปแบบนั้นตลอดช่วง REC จะยังไม่มีภาพระหว่าง REC
สถานะคัดลอกเพิ่มเฉพาะชนิด/ขนาด segment ไม่บันทึก bytes ภาพ เพื่อช่วยตรวจข้อมูลจริง
เริ่มมอนิเตอร์ **ก่อน REC** เพื่อหลีกเลี่ยงการเปิด EVF ระหว่างบันทึก หากกล้องกำลัง REC และ EVF ยังไม่พร้อม แอปจะให้รอ
ไม่ส่งคำสั่ง shutter, REC, เปลี่ยนโหมด, ISO/รูรับแสง/ชัตเตอร์/EV, format, ลบภาพ หรือเขียนเฟิร์มแวร์
ยังต้องเปลี่ยนค่า EVF output เพื่อรับภาพ USB และพยายามคืนเฉพาะค่าที่แอปเปลี่ยน ไม่ปิด EVF mode เมื่อ REC/อยู่ Movie/ไม่ทราบสถานะ recording และยกเลิกการคืนค่าแบบเลื่อนเวลาเมื่อไม่ปลอดภัย
จอกล้องอาจดับระหว่างส่ง USB ยังไม่รับรองภาพต่อเนื่องในทุกโหมด REC หรือกล้องรุ่นอื่น

## กล้องรุ่นอื่น

รุ่นนี้ยังรองรับเฉพาะ 600D; การเพิ่ม M50 หรือ Olympus ไม่ใช่แค่เปลี่ยน USB ID ดู [ผลตรวจและแผนขยายรุ่น](docs/CAMERA_COMPATIBILITY_TH.md)

## บิลด์และตรวจสอบ

Linux x86_64, Java 21+, Python 3.9+, Android API35/build-tools35.0.0/ECJ3.39.0 ไม่มี Gradle, AndroidX, browser หรือ Node runtime dependency

```sh
python3 tools/setup-tools.py build/toolchain
bash test.sh
bash build-android.sh
python3 tests/inspect-apk.py
```

กำหนด TOOLCHAIN เพื่อใช้ SDK ที่มีอยู่ได้ ผลลัพธ์ `build/600D-Companion-0.5.2-prototype.apk`
อย่าลบ build/prototype.keystore หากต้องการใช้กุญแจบิลด์ของคุณต่อ กุญแจเดิมของ APK สาธารณะไม่แจกในซอร์ส บิลด์เองจึงอาจลงทับรุ่นที่แจกไม่ได้
ผลตรวจ APK เป็นการตรวจไฟล์/manifest/DEX/signature ไม่ใช่ Android UI หรือ lifecycle test การตรวจลายเซ็นเทียบ 0.4.0 จะทำเมื่อมี APK รุ่นเดิมอยู่ใน checkout; ใช้ --require-signer-match เมื่อต้องการบังคับก่อนเผยแพร่

## ที่มาและใบอนุญาต

แยกจาก [EOS_ROM_MLV_Modify](https://github.com/itsamachom/EOS_ROM_MLV_Modify) ไม่มี ML/Canon firmware, ROM, cloud credential หรือ private key รวมในซอร์ส
PTP/EOS เขียนใหม่เพื่อ interoperability ไม่รวม libgphoto2; อ้างอิงข้อมูลโปรโตคอลจาก:

- [library.c](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/library.c): USB ID/EVF/segments
- [ptp.h](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/ptp.h), [ptp.c](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/ptp.c): identifiers/data layout
- [ptp-pack.c](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/ptp-pack.c), [config.c](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/config.c): events/Movie mode 0x0014/recording status

ซอร์สใช้ [MIT](LICENSE) มี Codex/LLM ช่วยพัฒนา ไม่ใช่ Canon Camera Connect และไม่ได้รับการรับรองจาก Canon/Magic Lantern/libgphoto2
[0.5.1 เดิม](downloads/0.5.1/), [0.5.0](downloads/0.5.0/), [0.4.0](downloads/0.4.0/) และรุ่นก่อนยังเก็บไว้พร้อมซอร์สเพื่ออ้างอิง/ย้อนกลับ เอกสาร RELEASE รุ่นเก่าอธิบายความสามารถในรุ่นนั้น
