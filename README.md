# 600D Monitor — Canon EOS to mobile

แอป Android **0.8.0-prototype** สำหรับใช้มือถือเป็นจอมอนิเตอร์ Live View ของ **Canon EOS 600D / Rebel T3i / Kiss X5** ผ่าน USB OTG
จอเดียวแนวนอน **รับ Live View ในทุกโหมดที่กล้องส่งได้** แสดงชื่อ Video/M/P/Av/Tv/Scene จาก EOS โดยไม่เปลี่ยนโหมดให้

## ดาวน์โหลด

- **[ZIP ติดตั้ง: APK + คู่มือ + checksum](downloads/0.8.0/600D-Companion-0.8.0-install.zip?raw=true)**
- **[APK 0.8.0](downloads/0.8.0/600D-Companion-0.8.0-prototype.apk?raw=true)** → Download raw file
- [คู่มือติดตั้งภาษาไทย](docs/INSTALL_TH.md) / [ซอร์สตรงรุ่น](downloads/0.8.0/600D-Companion-0.8.0-source.zip?raw=true)
- [SHA256SUMS](downloads/0.8.0/SHA256SUMS) / [BUILD_INFO](downloads/0.8.0/BUILD_INFO.json)
- [สิ่งที่เปลี่ยน](docs/RELEASE_0.8.0.md) / [หลักฐานทดสอบและข้อจำกัด](docs/TEST_RESULTS.md)

ติดตั้งบนมือถือ Android 8+ ไม่ใช่เฟิร์มแวร์กล้อง ไม่ต้องติดตั้ง ML เพิ่ม
ชื่อแอปเป็น **600D Monitor** ใช้ app ID เดิมและกุญแจ prototype เดียวกับ 0.4.0, versionCode 11 สำหรับติดตั้งทับ
**ยังไม่ได้ลอง 0.8.0 บน Android/600D จริงหรือ emulator** ผลทดสอบ host/บิลด์ไม่ยืนยัน fps ดีเลย์ ความแม่นยำโฟกัส หรือการส่งภาพระหว่าง REC

## การทำงานใหม่

1. เปิดแอป ต่อ OTG + USB Mini-B ที่ส่งข้อมูลได้ และอนุญาต USB
2. Video เริ่มรับภาพอัตโนมัติ ส่วนภาพนิ่งจะคืนการควบคุมให้กล้องก่อน แตะ **มอนิเตอร์** เมื่อพร้อมดู Live View ไม่เปลี่ยนโหมดกล้องให้
3. หมุนไปโหมดอื่น: ล้างเฟรมเก่า คืน EVF ที่เป็นเจ้าของ แล้วขอ Live View ในโหมดใหม่ต่อ ชื่อโหมดแสดงตามค่าที่กล้องรายงาน
4. ถ่าย/เริ่มและหยุด REC ปรับค่าแสง และโฟกัสที่ตัวกล้อง
5. แตะ **คืนกล้อง** ก่อนปรับค่า/ดูภาพที่ตัวกล้อง แล้วแตะ **มอนิเตอร์** เพื่อกลับมา เมื่อได้รับเหตุการณ์เพิ่มไฟล์ JPEG/RAW ใหม่ในโหมดภาพนิ่ง แอปคืนกล้องให้อัตโนมัติ ไม่เปิด Live View ซ้ำเองหลังกลับแอป
6. การคืนกล้องปิด remote/session และขอปิด EVF เฉพาะโหมดภาพนิ่งที่รู้จักและยืนยันว่าไม่ REC หากกล้องยังล็อกเมนู/Play ให้ถอดสาย USB ยังต้องตรวจพฤติกรรมกับกล้องจริง

ตัด gallery, thumbnail, ดาวน์โหลด, สาธิต, หน้าถ่ายภาพ, ปรับค่ากล้อง, ซูม และการนำทางหลายหน้าออกจากแอป
มี Popup **แสดงผล ⚙** สำหรับข้อมูลบนจอ เส้นตาราง และขนาด/ความหนาแน่น Peaking พร้อม **Peaking / Histogram** เป็นตัวช่วยเลือกเปิดได้ โดย **ปิดทั้งคู่ตั้งแต่เริ่ม** เพื่อให้เส้นทางแสดงภาพทำงานน้อยที่สุด

## หน้าจอใหม่

- ปุ่มไอคอน power/ตั้งค่า/Peaking/Histogram/grid อยู่ rail ด้านขวา แยกจากภาพ
- rail ซ้ายเลื่อนได้: ชื่อโหมดบรรทัดเดียว SD/แบต Histogram ตามด้วย Shutter / f, ISO, EV / WB, Focus, Lens แยกหัวข้อ/ค่าชัดเจน
- สถิตินักพัฒนาปิดตั้งแต่เริ่ม รวมถึงเมื่ออัปเกรดจาก 0.6.0 เปิดเองได้ใน Display
- ย้ายข้อมูลจากด้านล่างไปซ้ายทั้งหมด ไม่มี footer ใต้ภาพ
- ไม่มีหัว 600D VIDEO ไม่มีเวลามือถือ และไม่มีเวลาคงเหลือแบบประมาณที่ไม่มีข้อมูลรองรับ
- picture rectangle/rails มีขอบเขตแยกกัน ภาพยังคงสัดส่วน ไม่ครอปเพื่อให้เมนูพอดี

## ลดงานระหว่างกล้องกับจอ

```mermaid
flowchart LR
  USB[USB / EOS JPEG] --> Gate[อ่านโหมดกล้อง]
  Gate --> Latest[เก็บเฉพาะเฟรมล่าสุด]
  Latest --> Decode[Android JPEG decode]
  Decode --> Surface[Hardware SurfaceView]
  Gate -->|ยังไม่มีค่าโหมด| Wait[แสดงหน้ารอ]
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

รับ fps = จำนวน image response, แสดง fps = จำนวนครั้งส่งภาพให้ Surface, ไม่ยืนยันว่าแต่ละ response เป็นภาพเซ็นเซอร์ใหม่
USB ms = เวลาคำขออ่านเฟรม; Decode / Draw และหลังรับ→ส่งจอ ms วัดขั้นตอนในแอป **ไม่ใช่ motion-to-photon latency** และไม่รวมเวลาภายในกล้องก่อนส่ง
การส่ง Surface สำเร็จไม่ได้ยืนยันว่าพิกเซลปรากฏบนจอในเวลานั้นจริง กดค้างบรรทัดสถิติเพื่อคัดลอกสถานะวินิจฉัย
REC แสดงจากสถานะที่กล้องรายงาน ไม่ใช่คำสั่งเริ่มบันทึก
มีแถบ Shutter / รูรับแสง / ISO / EV แบบอ่านอย่างเดียวจาก EOS properties D102/D101/D103/D104 ไม่ใช่ปุ่มปรับค่า
ถ้ากล้องไม่ส่งค่าหรือไม่รู้จักรหัสจะแสดง —; ISO Auto แสดง Auto ไม่สร้างค่า ISO จริงที่ไม่ได้รับจากกล้อง

## Peaking / Histogram

- Peaking ใช้แนวทางจาก Magic Lantern: Laplacian หารายละเอียด กรองขอบใหญ่ และเกณฑ์ปรับตามภาพ วาดจุดเล็ก 1×1 / 2×2 / 3×3 แทนเส้นหนาปื้นแดง วิเคราะห์ไม่เกิน 720×480; REC ใช้ Y จากภาพกล้องโดยตรง ไม่ผ่าน RGB ที่อาจตัดสี
- Histogram เป็น luminance ของ preview (JPEG หรือ YUV) รวมเป็น 128 แท่ง ก่อนซูม (รุ่นนี้ไม่มีซูม) ไม่ใช่ RAW/RGB หรือข้อมูล clipping ของเซ็นเซอร์
- Histogram อย่างเดียววิเคราะห์ไม่เกิน 5 ครั้ง/วินาที ถ้าเปิด Peaking จะคำนวณตามเฟรม ใช้ buffer ซ้ำและจอง buffer ภาพวิเคราะห์เมื่อเปิดใช้งานครั้งแรก
- เป็นโค้ดเขียนใหม่ในมือถือ ไม่รวมซอร์ส GPL/overlay ของ Magic Lantern [อธิบายวิธีและที่มา](docs/PEAKING_METHOD_TH.md); ไม่ใช่ autofocus หรือการยืนยันโฟกัส
- Peaking อาจเน้น noise/ลวดลาย หรือพลาดขอบคอนทราสต์ต่ำ ควรตรวจโฟกัสด้วยตา

## ภาพระหว่าง REC: ถอดข้อมูลจริงแล้ว

0.8.0 รับ type 9 signed UYVY 720×480 พร้อม header 32 ไบต์ที่ยืนยันจากไฟล์ผู้ใช้ทั้งสองชุด คำนวณ RGB แล้วแสดงผ่าน Native Surface โดยตรง ไม่ต้องแปลงเป็น JPEG
ทดสอบ replay ผ่าน parser/decoder และเทียบทุกพิกเซลกับตัวตรวจอิสระแล้ว ดู [รายละเอียด decoder](docs/REAL_REC_DECODER.md)
ไม่เดารูปแบบจากขนาดอย่างเดียว หาก header/ขนาด/packing ต่างจาก profile ที่ยืนยันจะยังไม่รับรอง ใช้ปุ่มเก็บข้อมูลใน Popup เพื่อตรวจต่อได้
ภาพและไฟล์ส่วนตัวที่ส่งมาไม่ถูกใส่ GitHub/ซอร์ส ZIP

## Popup แสดงผล

- ขนาด Peaking: 1×1 / 2×2 / 3×3 (เริ่ม 2×2); กรองขอบใหญ่เปิดตั้งแต่เริ่ม เปลี่ยนได้ใน Popup
- ความหนาแน่นเป้าหมายโดยประมาณ: 0.5%, 1%, 2%, 3% ของจุดที่สุ่มตรวจ ก่อนขยายขนาด ค่าเริ่มใหม่ 0.5%; อัปเกรดยังจำค่าที่เลือกไว้
- เส้นตาราง: ปิด, 3×3, 4×4 ตามขอบภาพจริง
- เปิด/ปิดรายรายการ: โหมด, shutter, aperture, ISO, EV, WB, focus, ชื่อเลนส์, แบต, SD ว่าง, สถิติ USB (ปิดตั้งแต่เริ่ม)
- ค่าที่ไม่ส่งจะแสดงว่าไม่มีข้อมูล ไม่สร้างค่าหรือแช่ตัวเลขเก่าให้ดูเป็นค่าปัจจุบัน ตัวเลือกและ grid/peaking settings บันทึกใน native preferences

## แหล่งค่าจริงและส่วนที่ยังไม่มี

| ข้อมูล | แหล่งข้อมูล/ข้อจำกัด |
|---|---|
| Movie/REC | EOS mode/record events |
| Shutter/Av/ISO/EV | EOS properties ขออ่านต่อเนื่อง หนึ่ง field ทุก ~250 ms (ครบชุด ~2 s) ไม่กดชัตเตอร์/AF; สองไฟล์จริงส่งค่า 0 สำหรับ shutter/Av/ISO จึงยังไม่มี actual exposure จากช่องทางนี้ |
| WB/Focus/ชื่อเลนส์ | EOS property events ถ้ารุ่น/เลนส์ส่ง ไม่ใช่ระยะซูมปัจจุบัน |
| แบตกล้อง | Canon enum ระดับโดยประมาณ ไม่ตีความเลขรหัสเป็นเปอร์เซ็นต์ตรง ๆ |
| พื้นที่ SD ว่าง | PTP StorageInfo ทุก ~10 s เมื่อเปิดและกล้องรองรับ แสดงอายุถ้าค้างนาน ไม่เดาจาก bitrate |
| เวลา | ไม่แสดงนาฬิกามือถือหรือเวลาวิดีโอคงเหลือที่ไม่มีข้อมูลจริง |
| รับ/แสดง fps | จำนวน response/Surface submission ไม่ใช่ movie sensor fps |

actual Auto ISO ที่ ML เห็น, actual shutter ที่ Canon ไม่ส่ง, focal length ปัจจุบัน, อุณหภูมิ ML, ชื่อไฟล์ REC, movie fps จริง และกราฟิก ML ทั้งจอ **ยังไม่มีช่องทางอ่านใน APK นี้** จึงไม่ใส่ตัวเลขปลอม
[ช่องทาง ML telemetry/screen ยังต้องเพิ่มฝั่งกล้อง](docs/ML_SCREEN_TRANSPORT_TH.md) ไม่มีการแก้/แจก firmware ใหม่ใน 0.8.0

## ข้อจำกัดของการตรวจครั้งนี้

ตรวจ decoder ด้วยไฟล์จริงแล้ว **ยังไม่ได้ลอง APK 0.8.0 บน Android/600D จริงหรือ emulator** จึงต้องทดสอบ transition ก่อน/ระหว่าง/หลัง REC, Popup, storage read, EOS refresh และความเร็วบนเครื่องจริง
USB PTP ไม่ใช่ HDMI/UVC ภาพ preview ไม่ใช่สำเนาเมนู Canon/ML ทั้งจอ แอปไม่ส่ง shutter/REC/mode/exposure/firmware/card-delete writes; ยังตั้งและพยายามคืนเฉพาะ EVF เพื่อ monitor
เปลี่ยนโหมด/พักแอป/ถอดสายจะล้างเฟรมเก่า การเก็บตัวอย่าง response ยังเป็น opt-in ผ่าน Popup ไม่มีอัปโหลดเอง

## กล้องรุ่นอื่น

รุ่นนี้ยังรองรับเฉพาะ 600D; การเพิ่ม M50 หรือ Olympus ไม่ใช่แค่เปลี่ยน USB ID ดู [ผลตรวจและแผนขยายรุ่น](docs/CAMERA_COMPATIBILITY_TH.md)

## ZIP อยู่ที่ไหน

ใน downloads/0.8.0 มี INSTALL ZIP (APK+คู่มือ), SOURCE ZIP, APK ตรงและ SHA256SUMS ลิงก์อยู่ด้านบน
0.6.0 มี [ZIP ซอร์ส](downloads/0.6.0/600D-Companion-0.6.0-source.zip?raw=true) อยู่แล้ว แต่ยังไม่มี ZIP ติดตั้งแบบรวม APK รุ่นนี้เพิ่มชุดดังกล่าวให้ชัดเจน

## บิลด์และตรวจสอบ

Linux x86_64, Java 21+, Python 3.9+, Android API35/build-tools35.0.0/ECJ3.39.0 ไม่มี Gradle, AndroidX, browser หรือ Node runtime dependency

```sh
python3 tools/setup-tools.py build/toolchain
bash test.sh
bash build-android.sh
python3 tests/inspect-apk.py
```

กำหนด TOOLCHAIN เพื่อใช้ SDK ที่มีอยู่ได้ ผลลัพธ์ `build/600D-Companion-0.8.0-prototype.apk`
อย่าลบ build/prototype.keystore หากต้องการใช้กุญแจบิลด์ของคุณต่อ กุญแจเดิมของ APK สาธารณะไม่แจกในซอร์ส บิลด์เองจึงอาจลงทับรุ่นที่แจกไม่ได้
ผลตรวจ APK เป็นการตรวจไฟล์/manifest/DEX/signature ไม่ใช่ Android UI หรือ lifecycle test การตรวจลายเซ็นเทียบ 0.4.0 จะทำเมื่อมี APK รุ่นเดิมอยู่ใน checkout; ใช้ --require-signer-match เมื่อต้องการบังคับก่อนเผยแพร่

## ที่มาและใบอนุญาต

แยกจาก [EOS_ROM_MLV_Modify](https://github.com/itsamachom/EOS_ROM_MLV_Modify) ไม่มี ML/Canon firmware, ROM, cloud credential หรือ private key รวมในซอร์ส
PTP/EOS เขียนใหม่เพื่อ interoperability ไม่รวม libgphoto2; อ้างอิงข้อมูลโปรโตคอลจาก:

- [library.c](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/library.c): USB ID/EVF/segments
- [ptp.h](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/ptp.h), [ptp.c](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/ptp.c): identifiers/data layout
- [ptp-pack.c](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/ptp-pack.c), [config.c](https://github.com/gphoto/libgphoto2/blob/master/camlibs/ptp2/config.c): events/Movie mode 0x0014/recording status

ซอร์สใช้ [MIT](LICENSE) มี Codex/LLM ช่วยพัฒนา ไม่ใช่ Canon Camera Connect และไม่ได้รับการรับรองจาก Canon/Magic Lantern/libgphoto2
[0.6.0 เดิม](downloads/0.6.0/), [0.5.2](downloads/0.5.2/), [0.5.1](downloads/0.5.1/), [0.5.0](downloads/0.5.0/), [0.4.0](downloads/0.4.0/) และรุ่นก่อนยังเก็บไว้พร้อมซอร์สเพื่ออ้างอิง/ย้อนกลับ เอกสาร RELEASE รุ่นเก่าอธิบายความสามารถในรุ่นนั้น
