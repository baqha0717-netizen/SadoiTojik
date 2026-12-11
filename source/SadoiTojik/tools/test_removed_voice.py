from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];out=r/'build/removal-tests';out.mkdir(parents=True,exist_ok=True)
src=r/'app/src/main/java/tj/aminjon/sadoi'
files=[src/(n+'.java') for n in ['BuiltinEdits','LanguagePolicy','SymbolPreferences','SettingsSchema','LegacyVoiceCleanup']]+[r/'tests/host/RemovedVoiceTest.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.RemovedVoiceTest'],check=True)
