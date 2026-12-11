package tj.aminjon.sadoi;

import java.util.*;

/** Bounded Unicode symbol exclusions, also validated on backup restore. */
public final class SymbolPreferences {
    public static final String KEY="muted_symbols";
    public static boolean configurable(int cp){
        if(cp==0x02BC)return true; // Letter-shaped apostrophe, present in the symbol table.
        int t=Character.getType(cp);
        return Character.isValidCodePoint(cp)&&t!=Character.SURROGATE&&
            (t==Character.MATH_SYMBOL||t==Character.CURRENCY_SYMBOL||t==Character.MODIFIER_SYMBOL||t==Character.OTHER_SYMBOL||
             t==Character.CONNECTOR_PUNCTUATION||t==Character.DASH_PUNCTUATION||t==Character.START_PUNCTUATION||
             t==Character.END_PUNCTUATION||t==Character.INITIAL_QUOTE_PUNCTUATION||t==Character.FINAL_QUOTE_PUNCTUATION||t==Character.OTHER_PUNCTUATION);
    }
    public static String normalize(String value){
        if(value==null||value.length()>4096)throw new IllegalArgumentException("symbol_settings_size");
        SortedSet<Integer> set=new TreeSet<>();
        for(int i=0;i<value.length();){int cp=value.codePointAt(i);i+=Character.charCount(cp);if(!configurable(cp))throw new IllegalArgumentException("symbol_settings_character");set.add(cp);}
        if(set.size()>512)throw new IllegalArgumentException("symbol_settings_size");
        StringBuilder result=new StringBuilder();for(int cp:set)result.appendCodePoint(cp);return result.toString();
    }
    public static Set<Integer> decode(String value){
        Set<Integer> set=new HashSet<>();
        try{String valid=normalize(value);valid.codePoints().forEach(set::add);}catch(IllegalArgumentException ignored){}
        return Collections.unmodifiableSet(set);
    }
    public static String change(String value,int cp,boolean read){
        if(!configurable(cp))throw new IllegalArgumentException("symbol_settings_character");
        Set<Integer> set=new TreeSet<>(decode(value));if(read)set.remove(cp);else set.add(cp);
        StringBuilder result=new StringBuilder();for(int c:set)result.appendCodePoint(c);return normalize(result.toString());
    }
    private SymbolPreferences(){}
}
