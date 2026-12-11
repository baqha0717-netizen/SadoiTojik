from pathlib import Path
import subprocess
root=Path(__file__).resolve().parents[1]
out=root/'build/core-test';out.mkdir(parents=True,exist_ok=True)
java=root/'app/src/main/java/tj/aminjon/sadoi'
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-d',str(out),str(java/'TajikText.java'),str(java/'RobotSynth.java'),str(root/'tests/CoreTest.java')],check=True)
subprocess.run(['java','-cp',str(out),'CoreTest',str(root/'build/audio-test')],check=True)
