from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];src=r/'app/src/main/java/tj/aminjon/sadoi';out=r/'build/time-decimal-tests';out.mkdir(parents=True,exist_ok=True)
names=['BuiltinEdits','TajikText','TajikReading','TajikSymbols','TajikEmotions','TajikEmojiData','BilingualText','PronunciationRules','SymbolPreferences','PhoneNumbers']
files=[src/(name+'.java') for name in names]+[r/'tests/host/TimeDecimalTest.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.TimeDecimalTest'],check=True,timeout=30)
