from pathlib import Path
import json, subprocess
r=Path(__file__).resolve().parents[1];src=r/'app/src/main/java/tj/aminjon/sadoi'
out=r/'build/orthography-update';out.mkdir(parents=True,exist_ok=True)
names=['BuiltinEdits','TajikSymbols','TajikText','TajikReading','TajikEmotions','TajikEmojiData','SymbolPreferences','BilingualText','PronunciationRules','PhoneNumbers']
files=[src/(n+'.java') for n in names]+[r/'tests/host/OrthographyUpdateTest.java',r/'tests/host/UnchangedReadingSnapshot.java']
subprocess.run(['java','com.sun.tools.javac.Main','-encoding','UTF-8','-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.OrthographyUpdateTest'],check=True)
snapshot=json.loads((r/'tests/host/orthography-unchanged.json').read_text())
after=subprocess.check_output(['java','-cp',str(out),'tj.aminjon.sadoi.UnchangedReadingSnapshot',*[row[0] for row in snapshot]],text=True).splitlines()
assert len(after)==len(snapshot)
for (raw,before),actual in zip(snapshot,after):assert before==actual,(raw,before,actual)
print('PASS '+str(len(snapshot))+' date/time/phone/path/version/word contexts (decimal expectations updated in 0.11.5)')
