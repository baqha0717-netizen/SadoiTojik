from pathlib import Path
import json
import re
import subprocess
import xml.etree.ElementTree as ET

root=Path(__file__).resolve().parents[1]
java=root/'app/src/main/java/tj/aminjon/sadoi'
keys=set()
for path in java.glob('*.java'):
    for match in re.finditer(r'\btr\(\s*("(?:[^"\\]|\\.)*")',path.read_text()):
        keys.add(json.loads(match.group(1)))
    if path.name=='ReportShare.java':
        for match in re.finditer(r'UiLanguage.text\(activity,\s*("(?:[^"\\]|\\.)*")',path.read_text()):
            keys.add(json.loads(match.group(1)))
for language in ['en','fa']:
    values=json.loads((root/'app/src/main/assets'/('ui_'+language+'.json')).read_text())
    missing=keys-values.keys()
    assert not missing,(language,sorted(missing))
    assert all(values[key].strip() for key in keys)
    for topic in ['help','privacy']:
        assert (root/'app/src/main/assets'/(topic+'_'+language+'.txt')).stat().st_size>500
    print(language,'translations cover',len(keys),'UI messages')
out=root/'build/ui-update-test';out.mkdir(parents=True,exist_ok=True)
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-d',str(out),str(java/'UiLocalePolicy.java'),str(java/'UpdatePolicy.java'),str(root/'tests/UiUpdatePolicyTest.java')],check=True)
subprocess.run(['java','-cp',str(out),'UiUpdatePolicyTest'],check=True)
ns={'a':'http://schemas.android.com/apk/res/android'}
manifest=ET.parse(root/'app/src/main/AndroidManifest.xml')
permissions={e.get('{'+ns['a']+'}name') for e in manifest.findall('uses-permission')}
assert 'android.permission.INTERNET' in permissions
assert 'android.permission.REQUEST_INSTALL_PACKAGES' in permissions
provider=next(e for e in manifest.findall('application/provider') if e.get('{'+ns['a']+'}name').endswith('UpdateProvider'))
assert provider.get('{'+ns['a']+'}exported')=='false'
assert provider.get('{'+ns['a']+'}grantUriPermissions')=='true'
print('Update provider and required Android permissions checked')
