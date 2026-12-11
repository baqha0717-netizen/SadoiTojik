"""Generate the offline Java dictionary from the vendored Unicode CLDR snapshot.

No network access required. Sources and Unicode license: third_party/cldr/.
Only tts display names are used, never keyword synonyms (which are ambiguous).
"""
from pathlib import Path
import json,re

root=Path(__file__).resolve().parents[1]
source=root/'third_party/cldr'
def annotations(locale):
    result={}
    for suffix in ('' if locale!='tg' else '-annotations','-derived'):
        data=json.loads((source/f'cldr-{locale}{suffix}.json').read_text())
        result.update(data[next(iter(data))]['annotations'])
    return result
tg,ru,en=map(annotations,('tg','ru','en'))
territories=json.loads((source/'cldr-tg-territories.json').read_text())['main']['tg']['localeDisplayNames']['territories']
for code,name in territories.items():
    if re.fullmatch('[A-Z]{2}',code):
        flag=''.join(chr(ord(c)-ord('A')+0x1F1E6)for c in code)
        tg[flag]={'tts':['парчами '+name]}
def clean(name):
    return re.sub(r'\s+',' ',re.sub(r'[^\w\s]|_',' ',name)).strip()
rows=[]
for glyph,row in sorted(tg.items()):
    if not row.get('tts'):continue
    labels=[]
    for locale in (ru,en):
        labels+=locale.get(glyph,{}).get('tts',[])
    # In chat, the heart glyph represents affection rather than the card suit.
    overrides={'♥':'дил','©':'ҳуқуқи муаллиф','®':'тамғаи бақайдгирифташуда','™':'тамғаи тиҷоратӣ','↔':'тирча ба ду тараф','‽':'аломати саволу нидо'}
    overrides.update({'📀':'диски видеоӣ','⛎':'аломати морбардор','🆑':'тугмаи тоза кардан','🆔':'тугмаи шиносоӣ','🆖':'тугмаи эн ҷи','🆗':'тугмаи хуб','🅿':'аломати таваққуфгоҳ','🆘':'дархости ёрӣ','🆚':'аломати муқобилат'})
    name=overrides.get(glyph,clean(row['tts'][0]))
    rows.append((glyph,name,*dict.fromkeys(labels)))
# Author-edited tables are authoritative over the upstream CLDR display names.
# Keep this input in source so regeneration cannot silently undo corrections.
edited=root/'dictionary-source/01_Application_Tables'
if edited.exists():
    def table(name):
        for line in (edited/name).read_text('utf-8-sig').splitlines():
            if line and not line.startswith('#'):
                yield line.split('\t')
    names=dict(table('16_Emoji_Original_Names.txt'))
    aliases={}
    for glyph,label,spoken in table('17_Emoji_Original_Aliases.txt'):
        assert names[glyph]==spoken, ('Conflicting emoji name',glyph,label)
        aliases.setdefault(glyph,[]).append(label)
    assert set(names)=={r[0] for r in rows}, 'Emoji keys changed'
    rows=[(glyph,names[glyph],*dict.fromkeys(aliases.get(glyph,()))) for glyph,*_ in rows]
def q(s):return json.dumps(s,ensure_ascii=False)
text=['package tj.aminjon.sadoi;','', '/** Generated from Unicode CLDR; see third_party/cldr and licenses. */','final class TajikEmojiData {','    static void load(){']
chunks=[rows[i:i+70]for i in range(0,len(rows),70)]
for i in range(len(chunks)):text.append(f'        part{i}();')
text.append('    }')
for i,chunk in enumerate(chunks):
    text.append(f'    private static void part{i}()'+'{')
    for row in chunk:text.append('        TajikEmotions.add('+','.join(map(q,row))+');')
    text.append('    }')
text.append('}')
(root/'app/src/main/java/tj/aminjon/sadoi/TajikEmojiData.java').write_text('\n'.join(text)+'\n')
print('Generated',len(rows),'Tajik emoji names')
