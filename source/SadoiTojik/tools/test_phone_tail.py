from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];src=r/'app/src/main/java/tj/aminjon/sadoi';out=r/'build/phone-tail-tests';out.mkdir(parents=True,exist_ok=True)
names=['BuiltinEdits','PhoneNumbers','BilingualText','PronunciationRules','SymbolPreferences','TajikSymbols','TajikText','TajikReading','TajikEmotions','TajikEmojiData']
files=[src/(name+'.java') for name in names]+[r/'tests/host/PhoneTailTest.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-Xmx256m','-cp',str(out),'tj.aminjon.sadoi.PhoneTailTest'],check=True,timeout=90)
