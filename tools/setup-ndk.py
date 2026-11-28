#!/usr/bin/env python3
"""Install pinned official NDK r27c compiler/sysroot in a user-owned directory."""
import hashlib,pathlib,stat,sys,urllib.request,zipfile
root=pathlib.Path(sys.argv[1] if len(sys.argv)>1 else 'build/toolchain').resolve();root.mkdir(parents=True,exist_ok=True)
archive=root/'ndk-r27c.zip'
if not archive.exists():
    with urllib.request.urlopen('https://dl.google.com/android/repository/android-ndk-r27c-linux.zip',timeout=120) as src,archive.open('wb') as dst:
        while chunk:=src.read(1024*1024):dst.write(chunk)
h=hashlib.sha256()
with archive.open('rb') as f:
    while chunk:=f.read(1024*1024):h.update(chunk)
if h.hexdigest()!='59c2f6dc96743b5daf5d1626684640b20a6bd2b1d85b13156b90333741bad5cc':raise SystemExit('NDK checksum mismatch; remove archive and retry')
links=[]
with zipfile.ZipFile(archive) as z:
    for entry in z.infolist():
        if '/toolchains/llvm/prebuilt/linux-x86_64/' not in entry.filename and not entry.filename.endswith(('source.properties','NOTICE')):continue
        target=root/entry.filename
        if not target.resolve().is_relative_to(root):raise SystemExit('Unsafe NDK archive path')
        mode=entry.external_attr>>16
        if stat.S_ISLNK(mode):links.append((target,z.read(entry).decode()));continue
        if target.is_symlink():target.unlink()
        z.extract(entry,root)
        if mode:target.chmod(mode&0o777)
for path,target in links:
    if not (path.parent/target).resolve().is_relative_to(root):raise SystemExit('Unsafe NDK symlink')
    if path.exists() or path.is_symlink():path.unlink()
    path.symlink_to(target)
print('NDK ready:',root/'android-ndk-r27c')
