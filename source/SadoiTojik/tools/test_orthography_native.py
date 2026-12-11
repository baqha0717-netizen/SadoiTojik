from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];classes=r/'build/host-jvm';native=r/'build/host-native'
if not (native/'libRHVoice_jni.so').is_file():raise SystemExit('First run tools/build_host_test.py')
subprocess.run(['java','com.sun.tools.javac.Main','-encoding','UTF-8','-cp',str(classes),'-d',str(classes),str(r/'tests/host/OrthographyVoiceTest.java')],check=True)
subprocess.run(['java','-Djava.library.path='+str(native),'-cp',str(classes),'OrthographyVoiceTest',str(r/'app/src/main/assets/rhvoice'),str(r/'app/src/main/assets/rhvoice-extra'),str(r/'build/orthography-audio')],check=True,timeout=60)
