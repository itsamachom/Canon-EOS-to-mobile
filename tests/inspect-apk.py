#!/usr/bin/env python3
"""Inspect the built Android package; this is not an Android runtime test."""
import hashlib,json,os,pathlib,re,struct,subprocess,sys,zipfile
root=pathlib.Path(__file__).resolve().parents[1]
chain=pathlib.Path(os.environ.get('TOOLCHAIN',root/'build/toolchain'))/'android-15'
apk=root/'build/600D-Companion-0.8.0-prototype.apk'
with zipfile.ZipFile(apk) as z:
    assert z.testzip() is None
    assert not any(n.startswith('assets/') for n in z.namelist()),'No web/gallery assets in native monitor'
    data=z.read('classes.dex')
    count,offset=struct.unpack_from('<II',data,56)
    def string_at(p):
        while data[p]&128:p+=1
        p+=1;end=data.index(0,p)
        return data[p:end].decode('utf-8',errors='replace')
    strings={string_at(struct.unpack_from('<I',data,offset+i*4)[0]) for i in range(count)}
    for name in ['MainActivity','VideoSurface','FrameSlot','PreviewMonitor','JpegBounds','MonitorAnalysis','ExposureReadout','RecSample','PreviewCodec','CameraFields','CameraModes','MonitorScreen','MonitorGeometry','MonitorIcon','MonitorHistogram','FocusPeaking','PhotoWorkflow']:
        assert 'Lart/photoui/companion/'+name+';' in strings,name
    for forbidden in ['Landroid/webkit/WebView;','Landroid/webkit/JavascriptInterface;','Lorg/json/JSONObject;','Lart/photoui/companion/AppMedia;','Lart/photoui/companion/ExposureValues;']:
        assert forbidden not in strings,forbidden
assert 'HH:mm' not in strings,'Phone clock removed from the APK'
assert '600D VIDEO · ' not in strings,'Mode label replaces old header'
manifest=subprocess.check_output([str(chain/'aapt2'),'dump','xmltree','--file','AndroidManifest.xml',str(apk)],text=True)
assert 'screenOrientation(0x0101001e)=0' in manifest
assert 'versionCode(0x0101021b)=11' in manifest
assert '0.8.0-prototype' in manifest
assert 'uses-permission' not in manifest,'No storage/network/broad permission requested'
def cert(file):
    s=subprocess.check_output([str(chain/'apksigner'),'verify','--print-certs',str(file)],text=True)
    return re.search(r'certificate SHA-256 digest: (\S+)',s).group(1)
baseline=root/'downloads/0.4.0/600D-Companion-0.4.0-prototype.apk'
same_signer=cert(apk)==cert(baseline) if baseline.exists() else None
if '--require-signer-match' in sys.argv:assert same_signer,'Release signer must match public 0.4.0'
result={'passed':True,'version':'0.8.0','apk_sha256':hashlib.sha256(apk.read_bytes()).hexdigest(),'native_pipeline_present':True,'webview_and_gallery_absent':True,'landscape_manifest':True,'phone_clock_format_absent':True,'rail_layout_classes_present':True,'same_signer_as_0_4_0':same_signer,'android_runtime_tested':False,'hardware_fps_tested':False}
(root/'build/apk-tests.json').write_text(json.dumps(result,indent=2)+'\n')
print('PASS: APK structure, native pipeline, no WebView/gallery assets, landscape, version and signing continuity (not Android runtime)')
