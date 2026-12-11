from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];out=r/'build/symbol-selection-tests';out.mkdir(parents=True,exist_ok=True)
src=r/'app/src/main/java/tj/aminjon/sadoi'
names=['BuiltinEdits','SymbolPreferences','TajikSymbols','TajikText','TajikReading','TajikEmotions','TajikEmojiData','BilingualText','PhoneNumbers','PronunciationRules','SettingsSchema','LanguagePolicy']
files=[src/(n+'.java') for n in names]+[r/'tests/host/SymbolSelectionTest.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.SymbolSelectionTest'],check=True,timeout=30)
