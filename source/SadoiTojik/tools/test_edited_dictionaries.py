"""Verify edited export rows against actual Java tables; no Android device required."""
from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1]
out=r/'build/edited-dictionary-tests';out.mkdir(parents=True,exist_ok=True)
src=r/'app/src/main/java/tj/aminjon/sadoi'
names=['BuiltinEdits','SymbolPreferences','TajikSymbols','TajikText','TajikReading','TajikEmotions','TajikEmojiData','PhoneNumbers','BilingualText','LanguagePolicy','PronunciationRules']
files=[src/(name+'.java') for name in names]+[r/'tests/host/EditedDictionaryTest.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.EditedDictionaryTest',str(r/'dictionary-source/01_Application_Tables')],check=True)
