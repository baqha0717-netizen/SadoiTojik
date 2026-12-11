package tj.aminjon.sadoi;
import java.util.*;
/** Immutable collections: voice-specific first, then collection order. */
public final class PronunciationCatalog {
 public static final int MAX_GROUPS=32;public static final String DEFAULT_ID="personal",ALL="*";
 public static final class Group {
  public final String id,name,voice;public final boolean enabled;public final List<PronunciationRules.Rule> entries;
  public Group(String id,String name,String voice,boolean enabled,List<PronunciationRules.Rule> entries){
   if(id==null||!id.matches("[A-Za-z0-9_-]{1,64}"))throw new IllegalArgumentException("group_id");this.name=PronunciationRules.clean(name);
   if(this.name.isEmpty()||this.name.length()>80)throw new IllegalArgumentException("group_name");if(!ALL.equals(voice)&&!LanguagePolicy.NEURAL.equals(voice)&&!LanguagePolicy.selectedVoice(voice).equals(voice))throw new IllegalArgumentException("group_voice");
   new PronunciationRules(entries);this.id=id;this.voice=voice;this.enabled=enabled&&!LanguagePolicy.NEURAL.equals(voice);this.entries=Collections.unmodifiableList(new ArrayList<>(entries));
  }
  public Group withEntries(List<PronunciationRules.Rule> e){return new Group(id,name,voice,enabled,e);}
 }
 public final List<Group> groups;
 public PronunciationCatalog(List<Group> groups){if(groups.size()>MAX_GROUPS)throw new IllegalArgumentException("group_limit");Set<String> ids=new HashSet<>();int n=0;for(Group g:groups){if(!ids.add(g.id))throw new IllegalArgumentException("group_duplicate");n+=g.entries.size();}if(n>PronunciationRules.MAX_RULES)throw new IllegalArgumentException("limit");this.groups=Collections.unmodifiableList(new ArrayList<>(groups));}
 public static PronunciationCatalog legacy(List<PronunciationRules.Rule> e){return new PronunciationCatalog(Collections.singletonList(new Group(DEFAULT_ID,"Мой словарь",ALL,true,e)));}
 public int size(){int n=0;for(Group g:groups)n+=g.entries.size();return n;}
 public Group find(String id){for(Group g:groups)if(g.id.equals(id))return g;return null;}
 public PronunciationCatalog put(Group g){List<Group> a=new ArrayList<>(groups);for(int i=0;i<a.size();i++)if(a.get(i).id.equals(g.id)){a.set(i,g);return new PronunciationCatalog(a);}a.add(g);return new PronunciationCatalog(a);}
 public PronunciationCatalog remove(String id){List<Group> a=new ArrayList<>(groups);a.removeIf(g->g.id.equals(id));return new PronunciationCatalog(a);}
 public PronunciationRules rules(String voice){Map<String,PronunciationRules.Rule> a=new LinkedHashMap<>();for(int p=0;p<2;p++)for(Group g:groups)if(g.enabled&&(p==0?g.voice.equals(voice):ALL.equals(g.voice)))for(PronunciationRules.Rule r:g.entries)if(r.enabled&&!a.containsKey(PronunciationRules.key(r.source)))a.put(PronunciationRules.key(r.source),r);return new PronunciationRules(new ArrayList<>(a.values()));}
}
