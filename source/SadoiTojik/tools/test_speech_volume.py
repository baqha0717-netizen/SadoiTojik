from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];out=r/'build/speech-volume-tests';out.mkdir(parents=True,exist_ok=True)
src=r/'app/src/main/java'
names=['BuiltinEdits','SpeechVolume','PcmStream','ToneSettings','ToneFilter','PcmProcessor','BilingualSynthesis','BilingualText','PhoneNumbers','PronunciationRules','SymbolPreferences','TajikSymbols','TajikText','TajikReading','TajikEmotions','TajikEmojiData','SettingsSchema','LanguagePolicy']
files=[src/'tj/aminjon/sadoi'/(n+'.java') for n in names]+[src/'com/github/olga_yakovleva/rhvoice/TTSClient.java',r/'tests/host/SpeechVolumeTest.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.SpeechVolumeTest'],check=True,timeout=30)
