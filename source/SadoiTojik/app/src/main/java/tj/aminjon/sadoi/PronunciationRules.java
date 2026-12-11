package tj.aminjon.sadoi;
import java.text.Normalizer;import java.util.*;import java.util.regex.Pattern;
/** Bounded literal prefix tree, longest whole phrase, one pass without recursive substitutions. */
public final class PronunciationRules {
 public static final int MAX_RULES=10000;private static final Pattern SPACES=Pattern.compile("[\\s\\u00a0\\u202f]+");
 public static final class Rule {public final String source,replacement;public final boolean enabled;public Rule(String s,String r,boolean on){source=clean(s);replacement=clean(r);enabled=on;if(source.isEmpty()||source.length()>120||!source.matches("(?s).*\\p{L}.*"))throw new IllegalArgumentException("source");if(replacement.isEmpty()||replacement.length()>300)throw new IllegalArgumentException("replacement");}}
 public static final class Span {public final int start,end;Span(int a,int b){start=a;end=b;}}
 private static final class Node {int cp;Node first,next;String replacement;Node child(int value){for(Node n=first;n!=null;n=n.next)if(n.cp==value)return n;return null;}}
 private final Node root=new Node();private int size;public static final PronunciationRules EMPTY=new PronunciationRules(Collections.emptyList());
 public static String clean(String t){return SPACES.matcher(Normalizer.normalize(t==null?"":t,Normalizer.Form.NFC)).replaceAll(" ").trim();}public static String key(String t){return clean(t).toLowerCase(Locale.ROOT);}
 private static boolean word(int cp){int t=Character.getType(cp);return Character.isLetterOrDigit(cp)||cp=='_'||t==Character.LETTER_NUMBER||t==Character.OTHER_NUMBER||t==Character.NON_SPACING_MARK||t==Character.COMBINING_SPACING_MARK||t==Character.ENCLOSING_MARK;}
 private static boolean space(int cp){return Character.isWhitespace(cp)||cp==160||cp==0x202f;}
 public PronunciationRules(List<Rule> rules){if(rules.size()>MAX_RULES)throw new IllegalArgumentException("limit");Set<String> seen=new HashSet<>();for(Rule r:rules){String key=key(r.source);if(!seen.add(key))throw new IllegalArgumentException("duplicate");if(!r.enabled)continue;Node n=root;for(int i=0;i<key.length();){int cp=key.codePointAt(i);i+=Character.charCount(cp);Node next=n.child(cp);if(next==null){next=new Node();next.cp=cp;next.next=n.first;n.first=next;}n=next;}n.replacement=r.replacement;size++;}}
 public int size(){return size;}private static final class Match {int end;String value;}
 private Match match(String s,int at){if(at>0&&word(s.codePointBefore(at)))return null;Node n=root;Match found=null;for(int i=at;i<s.length();){int cp=s.codePointAt(i);i+=Character.charCount(cp);if(space(cp)){cp=32;while(i<s.length()&&space(s.codePointAt(i)))i+=Character.charCount(s.codePointAt(i));}else cp=Character.toLowerCase(cp);n=n.child(cp);if(n==null)break;if(n.replacement!=null&&(i==s.length()||!word(s.codePointAt(i)))){if(found==null)found=new Match();found.end=i;found.value=n.replacement;}}return found;}
 public List<Span> matches(String s){List<Span> out=new ArrayList<>();if(size==0)return out;for(int i=0;i<s.length();){Match m=match(s,i);if(m==null)i+=Character.charCount(s.codePointAt(i));else{out.add(new Span(i,m.end));i=m.end;}}return out;}
 public String apply(String text){if(size==0)return text;String s=Normalizer.normalize(text,Normalizer.Form.NFC);StringBuilder out=new StringBuilder();int copied=0;for(int i=0;i<s.length();){Match m=match(s,i);if(m==null)i+=Character.charCount(s.codePointAt(i));else{out.append(s,copied,i).append(m.value);i=m.end;copied=i;}}return out.append(s,copied,s.length()).toString();}
}
