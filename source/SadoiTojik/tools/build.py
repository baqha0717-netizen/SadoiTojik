"""Build the free 0.11.9 APK using official SDK tools and bundled offline assets.

Default updates tj.aminjon.sadoi. --former-paid updates the former 0.8 edition
with the same unrestricted functionality, using its existing external key.
No signing keys are included in distributed source.
"""
from pathlib import Path
import argparse,shutil,subprocess,zipfile,xml.etree.ElementTree as ET
p=argparse.ArgumentParser();p.add_argument('--tools',required=True,type=Path);p.add_argument('--output',required=True,type=Path)
p.add_argument('--keystore',type=Path);p.add_argument('--password-file',type=Path);p.add_argument('--unsigned',action='store_true',help='Prepare build without a signing key; APK is not installable until signed');p.add_argument('--former-paid',action='store_true');a=p.parse_args()
if not a.unsigned and (a.keystore is None or a.password_file is None):p.error('Signed build requires --keystore and --password-file')
r=Path(__file__).resolve().parents[1];tools=a.tools.resolve();package='tj.aminjon.sadoi.paid' if a.former_paid else 'tj.aminjon.sadoi';code='20' if a.former_paid else '37'
out=r/'build'/('former-paid-apk' if a.former_paid else 'free-apk')
if out.exists():shutil.rmtree(out)
for d in ('classes','dex','gen'):(out/d).mkdir(parents=True)
def run(*args):subprocess.run(list(map(str,args)),check=True,timeout=180)
module=r/'app/src/main'
run(tools/'aapt2','compile','--dir',module/'res','-o',out/'resources.zip')
ns='http://schemas.android.com/apk/res/android';ET.register_namespace('android',ns);manifest=ET.parse(module/'AndroidManifest.xml');manifest.getroot().set('package',package)

for provider in manifest.getroot().findall('application/provider'):
    suffix='.updates' if provider.get('{'+ns+'}name','').endswith('UpdateProvider') else '.reports'
    provider.set('{'+ns+'}authorities',package+suffix)
manifest.write(out/'AndroidManifest.xml',encoding='utf-8',xml_declaration=True)
run(tools/'aapt2','link','-o',out/'resources.apk','-I',tools/'android.jar','--manifest',out/'AndroidManifest.xml','--java',out/'gen','--custom-package','tj.aminjon.sadoi','--min-sdk-version','29','--target-sdk-version','35','--version-code',code,'--version-name','0.11.9','-A',module/'assets',out/'resources.zip')
identity=out/'gen/tj/aminjon/sadoi/AppIdentity.java';identity.parent.mkdir(parents=True,exist_ok=True);identity.write_text('package tj.aminjon.sadoi; public final class AppIdentity { public static final String PACKAGE="'+package+'"; private AppIdentity(){} }\n')
sources=[s for s in (module/'java').rglob('*.java') if s.name!='AppIdentity.java']+list((out/'gen').rglob('*.java'))
run('java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-cp',tools/'android.jar','-d',out/'classes',*sources)
run('java','-cp',tools/'r8.jar','com.android.tools.r8.D8','--release','--min-api','29','--lib',tools/'android.jar','--output',out/'dex',*sorted((out/'classes').rglob('*.class')))
with zipfile.ZipFile(out/'resources.apk') as original,zipfile.ZipFile(out/'base.apk','w',zipfile.ZIP_DEFLATED) as z:
 for entry in original.infolist():z.writestr(entry,original.read(entry.filename))
 for dex in (out/'dex').glob('*.dex'):z.write(dex,dex.name)
 for lib in (module/'jniLibs').rglob('*.so'):z.write(lib,Path('lib')/lib.relative_to(module/'jniLibs'))
run(tools/'zipalign','-f','4',out/'base.apk',out/'aligned.apk')
target=a.output.resolve();target.parent.mkdir(parents=True,exist_ok=True)
if a.unsigned:
    shutil.copyfile(out/'aligned.apk',target)
    print('UNSIGNED: no compatible signing key was supplied; do not distribute as an installable update')
else:
    run('java','-jar',tools/'apksigner.jar','sign','--ks',a.keystore.resolve(),'--ks-key-alias','sadoi','--ks-pass','file:'+str(a.password_file.resolve()),'--out',target,out/'aligned.apk')
    run('java','-jar',tools/'apksigner.jar','verify','--verbose',target)
print('Built',target.name,target.stat().st_size)
