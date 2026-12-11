from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];out=r/'build/service-tests';out.mkdir(parents=True,exist_ok=True)
src=r/'app/src/main/java';names=['BuiltinEdits','BuiltinDictionaryStore','TajikTtsService','PronunciationStore','PronunciationCatalog','CatalogCodec','DictionaryCodec','LanguagePolicy','DiagnosticCallback','RequestGuard','PhoneNumbers','BilingualText','BilingualSynthesis','PronunciationRules','SymbolPreferences','TajikSymbols','TajikText','TajikReading','TajikEmotions','TajikEmojiData','SpeechVolume','PcmStream','ToneSettings','ToneFilter','PcmProcessor']
files=[f for f in (r/'tests/service').rglob('*.java') if f.name!='PronunciationStore.java']+[src/'tj/aminjon/sadoi'/(name+'.java') for name in names]+[src/'com/github/olga_yakovleva/rhvoice/TTSClient.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-cp',str(r/'tests/lib/json.jar'),'-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-cp',str(out)+':'+str(r/'tests/lib/json.jar'),'tj.aminjon.sadoi.ServiceRoutingTest'],check=True,timeout=60)
