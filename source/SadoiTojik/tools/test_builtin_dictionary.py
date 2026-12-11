from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];src=r/'app/src/main/java/tj/aminjon/sadoi';out=r/'build/builtin-tests';out.mkdir(parents=True,exist_ok=True)
names=['BuiltinEdits','BuiltinDictionary','BilingualText','PronunciationRules','PhoneNumbers','SymbolPreferences','TajikSymbols','TajikText','TajikReading','TajikEmotions','TajikEmojiData']
files=[src/(name+'.java') for name in names]+[r/'tests/host/BuiltinDictionaryTest.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-Xmx256m','-cp',str(out),'tj.aminjon.sadoi.BuiltinDictionaryTest'],check=True,timeout=90)
