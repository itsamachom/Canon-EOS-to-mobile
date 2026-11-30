#!/usr/bin/env python3
"""Inspect the built Android package; this is not an Android runtime test."""
import hashlib,json,os,pathlib,re,struct,subprocess,sys,zipfile
root=pathlib.Path(__file__).resolve().parents[1]
chain=pathlib.Path(os.environ.get('TOOLCHAIN',root/'build/toolchain'))/'android-15'
apk=root/'build/600D-Companion-0.17.0-prototype.apk'
with zipfile.ZipFile(apk) as z:
    assert z.testzip() is None
    assert not any(n.startswith('assets/') for n in z.namelist()),'No web/gallery assets in native monitor'
    expected={'arm64-v8a':183,'armeabi-v7a':40,'x86_64':62}
    for abi,machine in expected.items():
        elf=z.read('lib/'+abi+'/libuvc_transport.so');assert elf[:4]==b'\x7fELF' and struct.unpack_from('<H',elf,18)[0]==machine
        wide=elf[4]==2;phoff=struct.unpack_from('<Q' if wide else '<I',elf,32 if wide else 28)[0];entry,countph=struct.unpack_from('<HH',elf,54 if wide else 42)
        for i in range(countph):
            ph=struct.unpack_from('<IIQQQQQQ' if wide else '<IIIIIIII',elf,phoff+i*entry)
            if ph[0]==1:
                offset,address,align=(ph[2],ph[3],ph[7]) if wide else (ph[1],ph[2],ph[7]);assert align>=16384 and offset%16384==address%16384,'16 KiB ELF alignment'
        for method in ['create','run','stop','destroy']:assert ('Java_art_photoui_companion_UvcNative_'+method).encode() in elf
        assert b'libc++_shared.so' not in elf,'Runtime statically linked'
    prior=root/'downloads/0.9.1/600D-Companion-0.9.1-prototype.apk'
    with zipfile.ZipFile(prior) as old:
        native_unchanged=all(z.read('lib/'+abi+'/libuvc_transport.so')==old.read('lib/'+abi+'/libuvc_transport.so') for abi in expected)
    assert native_unchanged,'Unexpected native transport change'
    assert 'res/raw/native_notices.txt' in z.namelist()
    data=z.read('classes.dex')
    count,offset=struct.unpack_from('<II',data,56)
    def string_at(p):
        while data[p]&128:p+=1
        p+=1;end=data.index(0,p)
        return data[p:end].decode('utf-8',errors='replace')
    string_list=[string_at(struct.unpack_from('<I',data,offset+i*4)[0]) for i in range(count)]
    strings=set(string_list)
    type_count,type_offset=struct.unpack_from('<II',data,64)
    def type_name(index):return string_list[struct.unpack_from('<I',data,type_offset+index*4)[0]]
    class_count,class_offset=struct.unpack_from('<II',data,96)
    scope_plain=False
    for i in range(class_count):
        cls,flags,parent=struct.unpack_from('<III',data,class_offset+i*32)
        if type_name(cls)=='Lart/photoui/companion/MonitorHistogram;':scope_plain=type_name(parent)=='Ljava/lang/Object;'
    assert scope_plain,'Scope must composite in renderer rather than a separate Android View'
    for name in ['MainActivity','VideoSurface','FrameSlot','JpegBounds','MonitorAnalysis','MonitorScreen','MonitorGeometry','MonitorIcon','MonitorHistogram','FocusPeaking','UvcCapture','UvcDescriptors','UvcNegotiation','UvcNative','Yuy2','Mjpeg','HdmiAspect','HdmiSignalGuard','UvcFrameFormat','UvcRecovery','UvcControls','UsbBytes','PreviewTools','FocusInset','AutoAspect','MonitorStyle','MonitorLayout','MonitorToolGrid','PeakingArea']:
        assert 'Lart/photoui/companion/'+name+';' in strings,name
    for forbidden in ['Ptp','EosCamera','EosSessionCleanup','PhotoWorkflow','PreviewMonitor','PreviewCodec','ExposureReadout','CameraModes','CameraFields','RecSample','AppMedia','ExposureValues']:
        assert not any(v.startswith('Lart/photoui/companion/'+forbidden+';') or v.startswith('Lart/photoui/companion/'+forbidden+'$') for v in strings),'Legacy camera code in APK: '+forbidden
    for forbidden in ['Landroid/webkit/WebView;','Landroid/webkit/JavascriptInterface;','Lorg/json/JSONObject;','Landroid/media/MediaRecorder;','Landroid/hardware/camera2/CameraManager;']:
        assert forbidden not in strings,forbidden
assert 'controlsUntil' not in strings and 'controlsShown' not in strings,'No auto-hide control state'
assert 'focusInsetArea' not in strings,'No percentage-area demagnification mode'
assert 'HH:mm' not in strings,'Phone clock removed from the APK'
assert any(v.startswith('HDMI Video Monitor') for v in strings),'Diagnostic version label missing'
assert 'sourceMode' not in strings and 'returnedToCamera' not in strings,'No old source/remote preferences used'
for text in ['เชื่อมต่อ','จัดภาพ','ตั้งค่า','โฟกัส','แสง','ตาราง','เกี่ยวกับ','getPackageInfo','versionName','เห็นภาพครบ','ขยายภาพ','คืนค่าเริ่มต้น','ขั้นสูง · สัดส่วนและ A/B','setCustomTitle','itsamachom','https://github.com/itsamachom/Canon-EOS-to-mobile']:
    assert text in strings,'Missing workflow/About item: '+text
resources=subprocess.check_output([str(chain/'aapt2'),'dump','resources',str(apk)],text=True)
for name in ['Mint','Blue','Violet','Amber']:
    match=re.search(r'style/MonitorDialog'+name+r'\n(.*?)(?=\n\s*resource|\n  type|\Z)',resources,re.S)
    assert match and '0x01010031=#ff' in match.group(1) and '0x010104e2=#ff' in match.group(1),'Opaque popup theme: '+name
filter_xml=subprocess.check_output([str(chain/'aapt2'),'dump','xmltree','--file','res/xml/device_filter.xml',str(apk)],text=True)
assert filter_xml.count('E: usb-device')==1 and 'class' in filter_xml and '=14' in filter_xml,'UVC-only attach filter'
assert 'vendor-id' not in filter_xml and 'product-id' not in filter_xml
manifest=subprocess.check_output([str(chain/'aapt2'),'dump','xmltree','--file','AndroidManifest.xml',str(apk)],text=True)
assert 'HDMI Video Monitor' in manifest,'Launcher label'
assert 'screenOrientation(0x0101001e)=0' in manifest
assert 'versionCode(0x0101021b)=22' in manifest
assert '0.17.0-prototype' in manifest
assert 'android.permission.CAMERA' in manifest
assert manifest.count('E: uses-permission')==1,'Only CAMERA permission; no network/storage/audio permission'
assert 'android.hardware.camera' in manifest and 'extractNativeLibs' in manifest
def cert(file):
    s=subprocess.check_output([str(chain/'apksigner'),'verify','--print-certs',str(file)],text=True)
    return re.search(r'certificate SHA-256 digest: (\S+)',s).group(1)
baseline=root/'downloads/0.4.0/600D-Companion-0.4.0-prototype.apk'
same_signer=cert(apk)==cert(baseline) if baseline.exists() else None
if '--require-signer-match' in sys.argv:assert same_signer,'Release signer must match public 0.4.0'
result={'passed':True,'version':'0.17.0','apk_sha256':hashlib.sha256(apk.read_bytes()).hexdigest(),'native_pipeline_present':True,'uvc_only':True,'native_transport_matches_0_9_1':native_unchanged,'legacy_camera_classes_absent':True,'uvc_only_attach_filter':True,'webview_and_gallery_absent':True,'landscape_manifest':True,'phone_clock_format_absent':True,'rail_layout_classes_present':True,'same_signer_as_0_4_0':same_signer,'uvc_native_abis':list(expected),'elf_16k_page_compatible':True,'camera_permission_only':True,'scope_renderer_not_android_view':True,'peaking_area_present':True,'custom_popup_header_present':True,'developer_project_link_present':True,'simple_framing_menu_present':True,'opaque_popup_themes':True,'workflow_groups_present':True,'about_package_version_reader_present':True,'android_runtime_tested':False,'hardware_fps_tested':False}
(root/'build/apk-tests.json').write_text(json.dumps(result,indent=2)+'\n')
print('PASS: APK structure, UVC-only pipeline, Canon PTP/camera code absent, UVC ABIs/ELF alignment, landscape, version and signing continuity (not Android runtime)')
