from pathlib import Path
import subprocess
root=Path(__file__).resolve().parents[1];out=root/'build/diagnostic-tests';out.mkdir(parents=True,exist_ok=True)
src=root/'app/src/main/java/tj/aminjon/sadoi'
files=[src/'BuiltinEdits.java']+list((root/'tests/diagnostics').rglob('*.java'))+[src/'DiagnosticRules.java',src/'DiagnosticCallback.java',src/'LanguagePolicy.java',src/'SymbolPreferences.java',src/'TajikSymbols.java',src/'TajikText.java',src/'TajikEmotions.java',src/'TajikEmojiData.java',src/'TajikReading.java',src/'PhoneNumbers.java',src/'BilingualText.java',src/'PronunciationRules.java',src/'SpeechStyle.java']
subprocess.run(['java','com.sun.tools.javac.Main','-source','8','-target','8','-Xlint:-options','-d',str(out),*map(str,files)],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.DiagnosticsTest'],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.LanguagePolicyTest'],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.TajikSymbolsTest'],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.TajikReadingTest'],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.BilingualTextTest'],check=True)
subprocess.run(['java','-cp',str(out),'tj.aminjon.sadoi.PronunciationRulesTest'],check=True)
