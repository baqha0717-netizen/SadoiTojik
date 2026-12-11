package tj.aminjon.sadoi;
import java.util.*;
import java.util.concurrent.*;

public final class BuiltinDictionaryTest {
 static int checks;static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
 interface Action{void run();}static void reject(Action action){boolean rejected=false;try{action.run();}catch(IllegalArgumentException expected){rejected=true;}check(rejected,"malformed edits rejected");}
 static String prepare(String source,boolean spell,boolean ignore,String muted){List<BilingualText.Part> p=BilingualText.prepare(source,"tg",1,0,spell,false,PronunciationRules.EMPTY,ignore,PhoneNumbers.GROUPED,muted);return p.isEmpty()?"":p.get(0).text;}
 public static void main(String[] args)throws Exception {
  List<BuiltinDictionary.Entry> entries=BuiltinDictionary.entries();check(entries.size()>800,"real bundled tables exposed");Set<String> ids=new HashSet<>(),categories=new HashSet<>();
  for(BuiltinDictionary.Entry e:entries){check(ids.add(e.id),"unique entry identity");categories.add(e.category);check(e.matches(e.example(),e.original),"search includes original source");
   BuiltinEdits edit=BuiltinEdits.EMPTY.change(e.id,"баррасӣ");check(BuiltinEdits.decode(edit.encode()).get(e.id,e.original).equals("баррасӣ"),"every entry can be stored losslessly");
   if(Arrays.asList("symbols","letters","emoji","abbreviations","units").contains(e.category)){
    String source=e.category.equals("units")?"5 "+e.example():e.example();
    String rendered=BuiltinEdits.use(edit,()->prepare(source,e.category.equals("letters"),false,""));check(rendered.contains("баррасӣ"),"visible entry actually affects reading: "+e.id+" source="+source+" output="+rendered);
   }
  }
  check(categories.size()==7,"all seven table groups exposed");
  String id=BuiltinEdits.id("symbols","аломати нидо");BuiltinEdits edits=BuiltinEdits.EMPTY.change(id,"ҳарфи дигар");
  check(BuiltinEdits.use(edits,()->prepare("!",false,false,"!")).isEmpty(),"muted symbol stays silent");
  check(prepare("!",false,false,"").equals("аломати нидо"),"snapshot does not leak into later requests");
  check(edits.change(id,"аломати нидо").size()==0&&edits.reset(id).size()==0,"original reading removes local override");
  check(edits.size()==1&&BuiltinEdits.EMPTY.size()==0,"snapshots immutable");
  try{BuiltinEdits.use(edits,()->{throw new IllegalStateException();});}catch(IllegalStateException expected){}
  check(prepare("!",false,false,"").equals("аломати нидо"),"scope unwinds after exception");
  BuiltinEdits nested=BuiltinEdits.EMPTY.change(id,"нав");String nestedResult=BuiltinEdits.use(edits,()->{check(BuiltinEdits.use(nested,()->prepare("!",false,false,"")).equals("нав"),"nested snapshot");return prepare("!",false,false,"");});check(nestedResult.equals("ҳарфи дигар"),"outer snapshot restored");
  ExecutorService worker=Executors.newSingleThreadExecutor();try{String other=BuiltinEdits.use(edits,()->{try{return worker.submit(()->prepare("!",false,false,"")).get();}catch(Exception e){throw new RuntimeException(e);}});check(other.equals("аломати нидо"),"different thread sees no user snapshot");}finally{worker.shutdownNow();}
  String emojiName=TajikEmotions.match("😀",0).name;BuiltinEdits emoji=BuiltinEdits.EMPTY.change(BuiltinEdits.id("emoji",emojiName),"озмоиши рӯй");check(BuiltinEdits.use(emoji,()->prepare("😀",false,true,"")).isEmpty(),"ignore emoji still wins");
  BuiltinEdits dates=BuiltinEdits.EMPTY.change(BuiltinEdits.id("months","январ"),"моҳи аввал").change(BuiltinEdits.id("days","якуми"),"рӯзи аввал");String date=BuiltinEdits.use(dates,()->prepare("01.01.2026",false,false,""));check(date.contains("рӯзи аввал моҳи аввали соли"),"date lookup uses edited table values");
  BuiltinEdits literal=BuiltinEdits.EMPTY.change(id,"$1 \\ аломат");check(BuiltinEdits.decode(literal.encode()).get(id,"").equals("$1 \\ аломат"),"codec preserves literal replacement characters");
  BuiltinEdits abbrev=BuiltinEdits.EMPTY.change(BuiltinEdits.id("abbreviations","Ҷумҳурии Тоҷикистон"),"$1 аломат");check(BuiltinEdits.use(abbrev,()->prepare("ҶТ",false,false,"")).contains("як"),"regex replacement is literal and does not read a group reference");
  reject(()->BuiltinEdits.decode("broken"));reject(()->BuiltinEdits.decode("sadoi-builtins-v1\nsymbols|x\tx\nsymbols|x\ty\n"));reject(()->BuiltinEdits.decode("sadoi-builtins-v1\nother|x\tx\n"));reject(()->BuiltinEdits.EMPTY.change(id,"  "));reject(()->BuiltinEdits.EMPTY.change(id,String.join("",Collections.nCopies(301,"a"))));
  System.out.println("PASS "+checks+" built-in browser/reading/codec/isolation checks; entries="+entries.size());
 }
}
