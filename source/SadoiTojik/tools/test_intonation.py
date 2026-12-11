"""Run against an unpacked 0.11.2 assets directory: python3 tools/test_intonation.py BASELINE_ASSETS"""
from pathlib import Path
import subprocess,sys
r=Path(__file__).resolve().parents[1]
if len(sys.argv)!=2:raise SystemExit(__doc__)
classes=r/'build/host-jvm';native=r/'build/host-native'
if not (native/'libRHVoice_jni.so').exists():raise SystemExit('First run tools/build_host_test.py')
subprocess.run(['java','com.sun.tools.javac.Main','-encoding','UTF-8','-cp',str(classes),'-d',str(classes),str(r/'tests/host/IntonationTest.java')],check=True)
subprocess.run(['java','-Djava.library.path='+str(native),'-cp',str(classes),'IntonationTest',sys.argv[1],str(r/'app/src/main/assets'),str(r/'build/intonation-audio')],check=True,timeout=120)
