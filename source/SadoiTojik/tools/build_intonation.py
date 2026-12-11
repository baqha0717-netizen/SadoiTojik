"""Compile native Tajik pitch targets. No acoustic weights or JNI changes.

Native dtree format is documented by src/core/dtree.cpp (u8 lengths/types).
Targets use the native pitch editor's voiced start/end and relative steps.
Only the final two syllables of questions/exclamations are edited.
"""
from pathlib import Path
r=Path(__file__).resolve().parents[1]
def string(s):
    b=s.encode(); assert len(b)<256; return bytes([len(b)])+b
def leaf(s):return b'\0\0'+string(s)
def eq(feature,value,yes,no):
    v=(b'\1'+bytes([value])) if isinstance(value,int) else (b'\0'+string(value))
    return b'\1'+string(feature)+v+yes+no
none=leaf('NONE')
def tail(final,previous):
    return eq('syl_break',4,leaf(final),eq('n.syl_break',4,leaf(previous),none))
# A relative rise from the original contour, followed by a firmer final rise.
question=tail('(s s)(e h]', '[s x)(e u)')
# A compact rise/fall for exclamations, without increasing signal amplitude.
exclamation=tail('(s s)(e l]', '[s x)(e h)')
tree=eq('utt_type','q',question,eq('utt_type','e',exclamation,none))
for group in ('rhvoice','rhvoice-extra'):
    p=r/'app/src/main/assets'/group/'languages/Tajik/pitch-mod.dt'
    p.write_bytes(tree)
print('Compiled Tajik question/exclamation contours:',len(tree),'bytes per language bundle')
