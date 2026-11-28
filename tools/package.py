#!/usr/bin/env python3
"""Bind a clean native-monitor source commit, host evidence and inspected signed APK."""
import datetime,hashlib,json,os,pathlib,re,shutil,subprocess,sys,xml.etree.ElementTree as ET,zipfile
root=pathlib.Path(__file__).resolve().parents[1]
def git(*args):return subprocess.check_output(['git',*args],cwd=root)
if git('status','--porcelain').strip():raise SystemExit('Commit source changes before packaging')
ns='{http://schemas.android.com/apk/res/android}';manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
version_name=manifest.attrib[ns+'versionName'];version=version_name.split('-')[0];version_code=int(manifest.attrib[ns+'versionCode'])
ptp=re.search(r'PASS: (\d+) PTP assertions \+ (\d+)',(root/'build/ptp-tests.txt').read_text())
movie=re.search(r'PASS: (\d+) monitor controller',(root/'build/movie-tests.txt').read_text())
codec=re.search(r'PASS: (\d+) preview codec/readout assertions; (\d+) private REC sample replays',(root/'build/codec-tests.txt').read_text())
layout=re.search(r'PASS: (\d+) mode-label',(root/'build/layout-tests.txt').read_text())
uvc=re.search(r'PASS: (\d+) UVC descriptor',(root/'build/uvc-tests.txt').read_text())
assert uvc and 'PASS:' in (root/'build/native-frame-tests.txt').read_text() and 'PASS:' in (root/'build/native-jni-tests.txt').read_text(),'Missing UVC/native evidence'
proof=json.loads((root/'build/apk-tests.json').read_text())
assert ptp and movie and codec and layout and proof['passed'] and proof['same_signer_as_0_4_0'] and proof['version']==version,'Missing matching test evidence'
commit=git('rev-parse','HEAD').decode().strip();out=root/'downloads'/version;out.mkdir(parents=True,exist_ok=True)
apk=root/'build'/f'600D-Companion-{version_name}.apk';apk_sha=hashlib.sha256(apk.read_bytes()).hexdigest()
assert proof['apk_sha256']==apk_sha,'Inspected APK changed'
with zipfile.ZipFile(apk) as z:
    assert z.testzip() is None and 'classes.dex' in z.namelist()
    assert not any(n.startswith('assets/') for n in z.namelist())
chain=pathlib.Path(os.environ.get('TOOLCHAIN',root/'build/toolchain'));signer=pathlib.Path(os.environ.get('BUILD_TOOLS',chain/'android-15'))/'apksigner'
def certificate(path):
    output=subprocess.check_output([str(signer),'verify','--print-certs',str(path)],text=True)
    return re.search(r'certificate SHA-256 digest: (\S+)',output).group(1)
cert=certificate(apk);same_signer=certificate(root/'downloads/0.4.0/600D-Companion-0.4.0-prototype.apk')==cert
if '--require-signer-match' in sys.argv:assert same_signer,'Signer must match public 0.4.0'
shutil.copy2(apk,out/apk.name)
source=out/f'600D-Companion-{version}-source.zip'
paths=['app','tools','tests','docs','README.md','LICENSE','.gitignore','build-android.sh','test.sh']
source.write_bytes(git('archive','--format=zip','--prefix=Canon-EOS-to-mobile-source/',commit,*paths))
with zipfile.ZipFile(source) as z:
    assert z.testzip() is None
    assert not any(n.endswith(('.keystore','.jks','.apk','.FIR','.BIN')) for n in z.namelist())
    for path in (root/'app').rglob('*'):
        if path.is_file():assert z.read('Canon-EOS-to-mobile-source/'+path.relative_to(root).as_posix())==path.read_bytes()
for src,name in [('docs/INSTALL_TH.md','INSTALL_TH.md'),(f'docs/RELEASE_{version}.md','RELEASE_NOTES.md'),('docs/TEST_RESULTS.md','TEST_RESULTS.md'),('LICENSE','LICENSE'),('docs/NATIVE_NOTICES.txt','NATIVE_NOTICES.txt'),('docs/HDMI_CAPTURE_TH.md','HDMI_CAPTURE_TH.md')]:shutil.copy2(root/src,out/name)
info={
 'version':version_name,'version_code':version_code,'package':manifest.attrib['package'],
 'repository':'https://github.com/itsamachom/Canon-EOS-to-mobile','source_commit':commit,
 'created_utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),
 'min_android_api':26,'target_android_api':35,'build_tools':'35.0.0','java_compiler':'ECJ 3.39.0',
 'physical_android_tested':False,'android_emulator_tested':False,'physical_camera_tested':False,
 'signing_certificate_sha256':cert,'signer_matches_public_0_4_0':same_signer,'signing':'prototype key; private key not included',
 'verification':{'ptp_assertions':int(ptp.group(1)),'monitor_assertions':int(movie.group(1)),'layout_assertions':int(layout.group(1)),'codec_readout_assertions':int(codec.group(1)),'private_rec_sample_replays':int(codec.group(2)),'uvc_host_assertions':int(uvc.group(1)),'uvc_descriptor_fuzz_cases':1500,'native_packet_fuzz_cases':10000,'native_sanitizers':'ASan+UBSan; LSan unavailable under tracing','native_jni_host_failure_tests':True,'malformed_parser_cases':int(ptp.group(2)),'apk_inspection':proof,'apk_v2_v3_signature':'verified'},
 'video_only':False,'preview_mode_policy':'all reported Canon modes; unavailable mode waits; unsupported numeric names shown as raw codes','event_poll_interval_ms':200,'mode_detection_timing':'between USB transactions; not a hard 200ms limit',
 'target_live_fps':12,'fps_selector':False,'screen_orientation':'landscape','remote_capture_controls':False,'exposure_controls':False,'gallery':False,'exposure_readout':True,
 'input_sources':['auto','Canon 600D USB PTP','HDMI Capture UVC MJPEG/YUY2'],
 'hdmi_uvc':{'native_abis':['arm64-v8a','armeabi-v7a','x86_64'],'ndk':'r27c','max_resolution':[1920,1080],'default_preference':'advertised MJPEG near 1280x720 and 30fps; YUY2 fallback','low_bandwidth_preference':'advertised mode near 640x480','bulk':True,'isochronous':True,'iso_packet_capacity_limit':3072,'max_frame_bytes':8388608,'requires_camera_runtime_permission':True,'requires_root':False,'camera_metadata':False,'rec_signal_hardware_tested':False,'stall_restart_attempts':2},
 'hdmi_display':{'actual_mjpeg_dimensions':True,'manual_aspects':['native','4:3','16:9','3:2'],'bar_guard_default':False,'bar_guard_recovery_clean_frames':3,'bar_guard_proves_signal_loss':False,'freeze_last_frame':False,'changes_camera_hdmi_mode':False},
 'user_hardware_reports':{'M50':'0.9.0 HDMI works well per user','600D':'0.9.0 HDMI bars/flicker, REC scaling, photo LV/shutter unavailable; not confirmed fixed in 0.9.1'},
 'rec_indicator':'No verified PTP REC source. D1B8 destination no longer shown as active REC; HDMI only embedded camera graphics.',
 'pipeline':'PTP USB or UVC USBFS/assembler -> latest-only frame -> MJPEG/Canon UYVY/UVC YUY2 decoder -> native SurfaceView',
 'analysis':'independent ML-principles Laplacian/edge suppression/adaptive threshold at <=720x480; native camera Y during verified UYVY REC; luminance histogram; not ML overlay; both OFF by default',
 'rec_sample':'explicit opt-in only; one response <=2 MiB, saved by Android picker; may include visible scene; no auto upload','actual_ml_screen_transport':False,'verified_type9_profile':'0x10000422 / 720x480 / 32-byte header / signed UYVY / 0x00020003','other_type9_profiles_supported':False,'display_options':'separate side icon rails, grouped exposure values and histogram on scrollable left; no footer, no phone clock or estimated remaining time, Peaking/grid/HUD controls','hardware_fps_verified':False,'end_to_end_latency_measured':False,
 'photo_workflow':'known-still EVF release independent of D1B8 destination; TFT+PC photo preview; camera-enumerated card destination only; UI unlock + remote 0/1 display reset + event/session closure; physical photo shutter recovery unverified',
 'live_view':'JPEG or the exact 600D UYVY REC profile replayed from 2 private captures; live Android/USB transition remains unverified',
 'apk_sha256':apk_sha,'license':'MIT application source; native runtime terms in NATIVE_NOTICES.txt'
}
(out/'BUILD_INFO.json').write_text(json.dumps(info,ensure_ascii=False,indent=2)+'\n')
bundle=out/f'600D-Companion-{version}-install.zip'
bundle_files=[apk.name,'INSTALL_TH.md','RELEASE_NOTES.md','TEST_RESULTS.md','LICENSE','NATIVE_NOTICES.txt','HDMI_CAPTURE_TH.md','BUILD_INFO.json']
with zipfile.ZipFile(bundle,'w',zipfile.ZIP_DEFLATED) as z:
    for name in bundle_files:z.write(out/name,name)
    z.writestr('SHA256SUMS',''.join(hashlib.sha256((out/n).read_bytes()).hexdigest()+'  '+n+'\n' for n in bundle_files))
with zipfile.ZipFile(bundle) as z:
    assert z.testzip() is None and z.read(apk.name)==apk.read_bytes()
    for line in z.read('SHA256SUMS').decode().splitlines():
        digest,name=line.split('  ',1);assert hashlib.sha256(z.read(name)).hexdigest()==digest
names=[apk.name,source.name,bundle.name,'INSTALL_TH.md','RELEASE_NOTES.md','TEST_RESULTS.md','LICENSE','NATIVE_NOTICES.txt','HDMI_CAPTURE_TH.md','BUILD_INFO.json']
(out/'SHA256SUMS').write_text(''.join(hashlib.sha256((out/n).read_bytes()).hexdigest()+'  '+n+'\n' for n in names))
print(json.dumps(info,ensure_ascii=False,indent=2))
