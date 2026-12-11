package android.os; public final class Bundle {
 public void putBoolean(String k,boolean value){v.put(k,value);}
 private final java.util.Map<String,Object> v=new java.util.HashMap<>();
 public String getString(String k,String d){Object x=v.get(k);return x instanceof String?(String)x:d;}
 public boolean getBoolean(String k,boolean d){Object x=v.get(k);return x instanceof Boolean?(Boolean)x:d;}
 public int getInt(String k,int d){Object x=v.get(k);return x instanceof Integer?(Integer)x:d;}
}
