from pathlib import Path
import subprocess
r=Path(__file__).resolve().parents[1];out=r/'build/store-tests';out.mkdir(parents=True,exist_ok=True)
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-encoding','UTF-8','-d',str(out),str(r/'app/src/main/java/tj/aminjon/sadoi/DiagnosticStore.java'),str(r/'tests/host/DiagnosticStoreTest.java')],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.DiagnosticStoreTest'],check=True)
