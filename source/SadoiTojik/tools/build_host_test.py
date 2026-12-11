"""Compile the same RHVoice/JNI source for a host JVM to test the bundled voice."""
from pathlib import Path
import subprocess,concurrent.futures,hashlib,os
root=Path(__file__).resolve().parents[1];src=root/'third_party/rhvoice/src';out=root/'build/host-native';out.mkdir(parents=True,exist_ok=True)
includes=[src/'include',src/'third-party/utf8',src/'third-party/rapidxml',src/'hts_engine',root/'third_party/rhvoice/external/libs/boost/include',root/'tests/host/include']
flags=['-fPIC','-O2','-DANDROID','-DENABLE_PKG=0','-DENABLE_SONIC=0','-DPACKAGE="RHVoice"','-DVERSION="1.18.4"','-DDATA_PATH=""','-DCONFIG_PATH=""','-DHTS_EMBEDDED','-DMAX_VOLUME=MAX_MAX_VOLUME','-DDEFAULT_PUNCTUATION_MODE=RHVoice_punctuation_some','-DMAX_RATE=3','-Wno-deprecated-declarations']
files=list((src/'hts_engine').glob('*.c'))+[p for p in (src/'core').glob('*.cpp')if p.name not in ('unidata.cpp','emoji_data.cpp')]+[src/'android/RHVoice-core/src/main/jni/native.cpp']
header_mtime=max(p.stat().st_mtime for inc in includes for p in inc.rglob('*') if p.is_file() and p.suffix in ('.h','.hpp'))
def compile_one(p):
    target=out/(hashlib.sha256(str(p).encode()).hexdigest()[:16]+'.o')
    if target.exists() and target.stat().st_mtime>max(p.stat().st_mtime,header_mtime):return target
    cmd=(['gcc','-std=c11'] if p.suffix=='.c' else ['g++','-std=c++11'])+flags+sum((['-I',str(inc)]for inc in includes),[])+['-c',str(p),'-o',str(target)]
    r=subprocess.run(cmd,capture_output=True,text=True)
    if r.returncode:raise RuntimeError(p.name+'\n'+r.stderr)
    return target
with concurrent.futures.ThreadPoolExecutor(max_workers=5) as pool:objects=list(pool.map(compile_one,files))
subprocess.run(['g++','-shared','-o',str(out/'libRHVoice_jni.so'),*map(str,objects),'-pthread','-lm'],check=True)
print('Built host JNI',len(objects),'translation units')
classes=root/'build/host-jvm';classes.mkdir(parents=True,exist_ok=True)
sources=list((root/'app/src/main/java/com/github/olga_yakovleva/rhvoice').glob('*.java'))+[root/'tests/host/android/text/TextUtils.java',root/'tests/host/FirdavsTest.java',root/'tests/host/AdditionalVoicesTest.java',root/'tests/host/WarmVoiceCacheTest.java',root/'tests/host/SpeechQualityTest.java',root/'app/src/main/java/tj/aminjon/sadoi/PronunciationRules.java',root/'app/src/main/java/tj/aminjon/sadoi/SpeechStyle.java',root/'app/src/main/java/tj/aminjon/sadoi/PhoneNumbers.java',root/'app/src/main/java/tj/aminjon/sadoi/BilingualText.java',root/'app/src/main/java/tj/aminjon/sadoi/BilingualSynthesis.java',root/'app/src/main/java/tj/aminjon/sadoi/PcmProcessor.java',root/'app/src/main/java/tj/aminjon/sadoi/SpeechVolume.java',root/'app/src/main/java/tj/aminjon/sadoi/PcmStream.java',root/'app/src/main/java/tj/aminjon/sadoi/ToneSettings.java',root/'app/src/main/java/tj/aminjon/sadoi/ToneFilter.java',root/'app/src/main/java/tj/aminjon/sadoi/WarmVoiceCache.java',root/'app/src/main/java/tj/aminjon/sadoi/LanguagePolicy.java',root/'app/src/main/java/tj/aminjon/sadoi/FirdavsProfile.java',root/'app/src/main/java/tj/aminjon/sadoi/SymbolPreferences.java',root/'app/src/main/java/tj/aminjon/sadoi/TajikSymbols.java',root/'app/src/main/java/tj/aminjon/sadoi/TajikText.java',root/'app/src/main/java/tj/aminjon/sadoi/TajikEmotions.java',root/'app/src/main/java/tj/aminjon/sadoi/TajikEmojiData.java',root/'app/src/main/java/tj/aminjon/sadoi/TajikReading.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-d',str(classes),*map(str,sources)],check=True)
subprocess.run(['java','-Djava.library.path='+str(out),'-cp',str(classes),'FirdavsTest',str(root/'app/src/main/assets/rhvoice'),str(root/'build/firdavs-audio')],check=True)

subprocess.run(['java','-Djava.library.path='+str(out),'-cp',str(classes),'AdditionalVoicesTest',str(root/'app/src/main/assets/rhvoice'),str(root/'app/src/main/assets/rhvoice-extra'),str(root/'build/additional-audio')],check=True)

subprocess.run(['java','-Djava.library.path='+str(out),'-cp',str(classes),'WarmVoiceCacheTest',str(root/'app/src/main/assets/rhvoice'),str(root/'app/src/main/assets/rhvoice-extra'),str(root/'build/cache-tests')],check=True)


subprocess.run(['java','-Djava.library.path='+str(out),'-cp',str(classes),'SpeechQualityTest',str(root/'app/src/main/assets/rhvoice'),str(root/'app/src/main/assets/rhvoice-extra'),str(root/'build/quality-audio')],check=True)
