from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];out=r/'build/collections-tone';out.mkdir(parents=True,exist_ok=True);src=r/'app/src/main/java';jar=r/'tests/lib/json.jar'
names=['BuiltinEdits','PronunciationRules','PronunciationCatalog','CatalogCodec','DictionaryCodec','PronunciationStore','LanguagePolicy','BackupManager','SettingsSchema','SymbolPreferences','AppVersion','ToneSettings','ToneFilter','PcmStream','PcmProcessor','SpeechVolume']
files=list((r/'tests/transfer').rglob('*.java'))+[src/'tj/aminjon/sadoi'/(name+'.java') for name in names]+[src/'com/github/olga_yakovleva/rhvoice/TTSClient.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-cp',str(jar),'-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-Xmx256m','-cp',str(out)+':'+str(jar),'tj.aminjon.sadoi.CollectionsToneTest',str(out/'private')],check=True,timeout=60)
