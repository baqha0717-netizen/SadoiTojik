"""Host-only checks. Requires org.json test runtime; does not claim Android device QA.

--host-library may point to libRHVoice_jni.so built from the bundled native source
using tools/build_host_test.py. Without it, only pure Java/transfer checks run.
"""
from pathlib import Path
import argparse,subprocess
p=argparse.ArgumentParser();p.add_argument('--json-runtime',required=True,type=Path);p.add_argument('--host-library',type=Path);args=p.parse_args()
root=Path(__file__).resolve().parents[1];src=root/'app/src/main/java';build=root/'build/release070';build.mkdir(parents=True,exist_ok=True)
def compile_run(folder,files,main,extra=(),vm=()):
 out=build/folder;out.mkdir(parents=True,exist_ok=True);jar=str(args.json_runtime.resolve())
 subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-cp',jar,'-d',str(out),*map(str,files)],check=True)
 subprocess.run(['java',*vm,'-cp',str(out)+':'+jar,main,*map(str,extra)],check=True)
names=['BuiltinEdits','PronunciationRules','DictionaryCodec','SymbolPreferences','SettingsSchema','LanguagePolicy','RequestGuard','SpeechStyle','ReadingProfile','SymbolPreferences','TajikSymbols','TajikText','TajikEmotions','TajikEmojiData','TajikReading','PcmProcessor','SpeechVolume','PcmStream','ToneSettings','ToneFilter']
files=[src/'tj/aminjon/sadoi'/f'{n}.java' for n in names]+[src/'com/github/olga_yakovleva/rhvoice/TTSClient.java',root/'tests/host/Release070Test.java']
compile_run('pure',files,'Release070Test')
names=['BackupManager','DictionaryCodec','PronunciationRules','PronunciationStore','PronunciationCatalog','CatalogCodec','SymbolPreferences','SettingsSchema','LanguagePolicy','AppVersion']
compile_run('backup',[f for f in (root/'tests/transfer').rglob('*.java') if f.name!='CollectionsToneTest.java']+[src/'tj/aminjon/sadoi'/f'{n}.java' for n in names],'tj.aminjon.sadoi.BackupTest',[build/'backup/private'])
if args.host_library:
 names=['PronunciationRules','LanguagePolicy','RequestGuard','SpeechStyle','ReadingProfile','SymbolPreferences','TajikSymbols','TajikText','TajikEmotions','TajikEmojiData','TajikReading','PcmProcessor','SpeechVolume','PcmStream','ToneSettings','ToneFilter','WarmVoiceCache','BilingualSynthesis','PhoneNumbers','BilingualText','FirdavsProfile']
 files=[src/'tj/aminjon/sadoi'/f'{n}.java' for n in names]+list((src/'com/github/olga_yakovleva/rhvoice').glob('*.java'))+[root/'tests/host/android/text/TextUtils.java',root/'tests/host/AdditionalVoicesTest.java',root/'tests/host/Release070NativeTest.java']
 compile_run('native',files,'Release070NativeTest',[root/'app/src/main/assets/rhvoice',root/'app/src/main/assets/rhvoice-extra',build/'native-audio'],['-Djava.library.path='+str(args.host_library.resolve().parent)])
