#!/usr/bin/env python3
"""Bind a clean HDMI-only source commit, current host evidence and inspected signed APK."""
import datetime,hashlib,json,os,pathlib,re,shutil,subprocess,sys,xml.etree.ElementTree as ET,zipfile
root=pathlib.Path(__file__).resolve().parents[1]
def git(*args):return subprocess.check_output(['git',*args],cwd=root)
if git('status','--porcelain').strip():raise SystemExit('Commit source changes before packaging')
ns='{http://schemas.android.com/apk/res/android}'
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml').getroot()
version_name=manifest.attrib[ns+'versionName'];version=version_name.split('-')[0];version_code=int(manifest.attrib[ns+'versionCode'])
uvc=re.search(r'PASS: (\d+) UVC descriptor',(root/'build/uvc-tests.txt').read_text())
layout=re.search(r'PASS: (\d+) HDMI layout',(root/'build/layout-tests.txt').read_text())
for path in ['analysis-tests.txt','native-frame-tests.txt','native-jni-tests.txt']:
    assert 'PASS:' in (root/'build'/path).read_text(),'Missing '+path
proof=json.loads((root/'build/apk-tests.json').read_text())
assert uvc and layout and proof['passed'] and proof['version']==version and proof['uvc_only'] and proof['legacy_camera_classes_absent'] and proof['uvc_only_attach_filter'] and proof['same_signer_as_0_4_0'],'Missing matching HDMI-only proof'
commit=git('rev-parse','HEAD').decode().strip()
apk=root/'build'/f'600D-Companion-{version_name}.apk';apk_sha=hashlib.sha256(apk.read_bytes()).hexdigest()
assert proof['apk_sha256']==apk_sha,'Inspected APK changed'
with zipfile.ZipFile(apk) as z:assert z.testzip() is None and 'classes.dex' in z.namelist()
chain=pathlib.Path(os.environ.get('TOOLCHAIN',root/'build/toolchain'));signer=pathlib.Path(os.environ.get('BUILD_TOOLS',chain/'android-15'))/'apksigner'
def certificate(file):
    output=subprocess.check_output([str(signer),'verify','--print-certs',str(file)],text=True)
    return re.search(r'certificate SHA-256 digest: (\S+)',output).group(1)
cert=certificate(apk);same=certificate(root/'downloads/0.4.0/600D-Companion-0.4.0-prototype.apk')==cert
if '--require-signer-match' in sys.argv:assert same,'Signer must match prior public APK'
out=root/'downloads'/version;out.mkdir(parents=True,exist_ok=True);shutil.copy2(apk,out/apk.name)
source=out/f'600D-Companion-{version}-source.zip'
source.write_bytes(git('archive','--format=zip','--prefix=Canon-EOS-to-mobile-source/',commit,'app','tools','tests','docs','README.md','LICENSE','.gitignore','build-android.sh','test.sh'))
with zipfile.ZipFile(source) as z:
    assert z.testzip() is None
    assert not any(n.endswith(('.keystore','.jks','.apk','.FIR','.BIN')) for n in z.namelist())
    assert not any('/app/src/main/java/art/photoui/companion/'+name+'.java' in n for n in z.namelist() for name in ['Ptp','EosCamera','PhotoWorkflow','RecSample'])
    for path in (root/'app').rglob('*'):
        if path.is_file():assert z.read('Canon-EOS-to-mobile-source/'+path.relative_to(root).as_posix())==path.read_bytes()
copy_files=[('docs/INSTALL_TH.md','INSTALL_TH.md'),(f'docs/RELEASE_{version}.md','RELEASE_NOTES.md'),('docs/TEST_RESULTS.md','TEST_RESULTS.md'),('docs/VIDEO_VALIDATION_TH.md','VIDEO_VALIDATION_TH.md'),('docs/HDMI_CAPTURE_TH.md','HDMI_CAPTURE_TH.md'),('docs/LIVESTREAM_OPTIONS_TH.md','LIVESTREAM_OPTIONS_TH.md'),('docs/NATIVE_NOTICES.txt','NATIVE_NOTICES.txt'),('LICENSE','LICENSE')]
for src,name in copy_files:shutil.copy2(root/src,out/name)
info={
 'version':version_name,'version_code':version_code,'package':manifest.attrib['package'],'launcher_label':'HDMI Video Monitor',
 'repository':'https://github.com/itsamachom/Canon-EOS-to-mobile','source_commit':commit,'created_utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),
 'min_android_api':26,'target_android_api':35,'build_tools':'35.0.0','java_compiler':'ECJ 3.39.0','ndk':'r27c',
 'physical_android_tested':False,'android_emulator_tested':False,'physical_camera_tested':False,'physical_capture_tested':False,
 'signing_certificate_sha256':cert,'signer_matches_public_0_4_0':same,'signing':'prototype key; private key not included',
 'verification':{'uvc_host_assertions':int(uvc.group(1)),'layout_assertions':int(layout.group(1)),'uvc_descriptor_fuzz_cases':1500,'native_packet_fuzz_cases':10000,'native_sanitizers':'ASan/UBSan; LSan disabled under host tracing','analysis_tests':'synthetic histogram/fine detail/flat and blur rejection, Zebra thresholds and stripes, Waveform mapping, calibrated border classifier hysteresis and ambiguity rejection, synthetic HDMI HUD exclusion before Peaking threshold and clipped mask dilation','native_jni_host_failure_tests':True,'apk_inspection':proof,'apk_v2_v3_signature':'verified'},
 'video_workflow_only':True,'photo_workflow':False,'camera_mode_detection':False,'camera_mode_enforced':False,'camera_rec_state_available':False,
 'input_sources':['HDMI Capture UVC'],'direct_camera_ptp':False,'camera_remote_commands':False,'camera_exposure_controls':False,'livestream_sender':False,'record_to_phone':False,'audio_capture':False,'gallery':False,
 'manual_start_on_launch':True,'capture_presence_on_launch':'read-only device enumeration','remember_enabled_tools':['Peaking','Zebra','scope'],'auto_aspect_preserves_main_zoom':True,'initial_migration':'earlier HDMI baseline preserved; first 0.14 upgrade resets inset to true 2x, ignores old area preference, persistent fixed docks',
 'uvc':{'native_abis':['arm64-v8a','armeabi-v7a','x86_64'],'native_transport_matches_0_9_1':proof['native_transport_matches_0_9_1'],'formats':['MJPEG','YUY2'],'max_descriptor_resolution':[1920,1080],'iso_packet_capacity_limit':3072,'max_frame_bytes':8388608,'root_required':False,'camera_permission_required':True,'requested_camera_controls':False,'controls_allowlist':'VS GET_LEN/GET_CUR PROBE, SET_CUR PROBE/COMMIT','default_preference':'advertised MJPEG near 1280x720 and 30fps; YUY2 fallback','low_bandwidth_preference':'advertised mode near 640x480','consecutive_stall_restarts':2,'recovery_budget_reset':'at least 3 complete USB frames spanning at least 2000ms'},
 'pipeline':'UVC USBFS/assembler -> source-token and frame-epoch latest-only queue -> MJPEG/YUY2 decoder -> SurfaceView',
 'display':{'orientation':'landscape','native_aspect_default':True,'manual_aspects':['native','4:3','16:9','3:2'],'manual_profiles':['A','B'],'height_correction_percent':[75,150],'fit':'complete frame default in compact center viewport','reserved_left_dp':64,'previous_reserved_left_dp':120,'simple_framing_actions':['see entire image','enlarge','reset'],'framing_percent_range':[100,200],'framing_step_percent':5,'framing_crop_warning':True,'reset_preserves_advanced_aspect':True,'advanced_aspect_location':'Settings -> Advanced','permanent_rail_reservations':True,'auto_hide':False,'hide_button':False,'scope_floating_window':False,'scope_composition':'cached bitmap on same canvas/layout as video and inset','scope_cache_max_update_hz':5,'shared_layout_snapshot':True,'tool_layout':'left connect/framing/settings, right focus/exposure/grid','workflow_panels':'persistent adjustment panels at right edge','about_version':'installed PackageManager versionName/versionCode','developer':'itsamachom','project_url':'https://github.com/itsamachom/Canon-EOS-to-mobile','appearance':{'palettes':['mint','ocean','lavender','amber'],'panel_opacity_percent':[0,40,65,85,100],'background':'outside video frame only','rounded_controls':True,'popup_opacity_percent':100,'popup_transparency_follows_toolbar':False,'popup_title_band':'opaque darker custom title with bold text and 2dp divider'},'focus_inset':{'default_enabled':True,'position':'available margin below left controls, separate from scope','size_dp':[64,160],'magnification':[2,4],'default_magnification':2,'linear_magnification_relative_to_main':True,'percentage_mode_removed':True,'main_video_resized_on_toggle':False,'insufficient_space':'hide'},'automatic_aspect':{'experimental':True,'requires_calibration':True,'calibration_samples':12,'signature_max_hz':5,'matching_samples_to_switch':6,'cooldown_ms':2000,'camera_rec_telemetry':False,'near_black_or_unknown':'hold current profile','different_capture_vid_pid':'clear calibration'},'magnification':[1,2,4],'magnifier_reset':'manual profile switch or new connection; new input restores 100% framing','zebra_preview_percent':[70,80,90,95,100],'scope_modes':['off','histogram_luma','waveform_luma'],'scope_analysis_max_hz':5,'scope_region':'entire preview including embedded camera/ML graphics, independent of zoom','calibrated_ire':False,'peaking_sampling':'every interior pixel of allowed source ROI, analysis up to 720x480','peaking_area':{'default':'M50-style safe margins','default_percent_LTRB':[20,16,18,22],'custom_margin_range_percent':[0,40],'full_frame_option':True,'excluded_pixels_affect_threshold':False,'dilation_clipped':True,'semantic_text_detection':False},'actual_mjpeg_dimensions':True,'bar_guard_default':False,'bar_guard_proves_signal_loss':False,'freeze_last_scene_as_live':False,'peaking_histogram_grid_optional':True,'camera_metadata_fields':False,'rec_badge':False},
 'hardware_fps_verified':False,'end_to_end_latency_measured':False,'camera_rec_button_fixed':False,
 'acceptance':'See VIDEO_VALIDATION_TH.md: bare camera REC -> REC with HDMI before starting app -> three REC cycles with app. User hardware verification still required.',
 'previous_user_reports':'M50 HDMI on 0.9.0 was reported working; later capture/REC failures were reported. Latest 600D screenshots show before/during REC with geometry changes; none proves 0.14.0 hardware success or disappearance of dropouts.',
 'apk_sha256':apk_sha,'license':'MIT application source; native runtime terms in NATIVE_NOTICES.txt'
}
(out/'BUILD_INFO.json').write_text(json.dumps(info,ensure_ascii=False,indent=2)+'\n')
bundle_names=[apk.name,*[name for _,name in copy_files],'BUILD_INFO.json']
bundle=out/f'600D-Companion-{version}-install.zip'
with zipfile.ZipFile(bundle,'w',zipfile.ZIP_DEFLATED) as z:
    for name in bundle_names:z.write(out/name,name)
    z.writestr('SHA256SUMS',''.join(hashlib.sha256((out/n).read_bytes()).hexdigest()+'  '+n+'\n' for n in bundle_names))
with zipfile.ZipFile(bundle) as z:
    assert z.testzip() is None and z.read(apk.name)==apk.read_bytes()
    for line in z.read('SHA256SUMS').decode().splitlines():
        digest,name=line.split('  ',1);assert hashlib.sha256(z.read(name)).hexdigest()==digest
names=[apk.name,source.name,bundle.name,*[name for _,name in copy_files],'BUILD_INFO.json']
(out/'SHA256SUMS').write_text(''.join(hashlib.sha256((out/n).read_bytes()).hexdigest()+'  '+n+'\n' for n in names))
print(json.dumps(info,ensure_ascii=False,indent=2))
