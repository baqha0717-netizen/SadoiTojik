package tj.aminjon.sadoi;

import java.net.URI;
import java.util.regex.Pattern;

/** Validates public GitHub update metadata before anything is downloaded. */
public final class UpdatePolicy {
    public static final String OWNER="baqha0717-netizen",REPOSITORY="SadoiTojik";
    public static final String PAGE="https://github.com/"+OWNER+"/"+REPOSITORY+"/releases/latest";
    public static final String API="https://api.github.com/repos/"+OWNER+"/"+REPOSITORY+"/releases/latest";
    public static final long MAX_APK=250L*1024*1024;
    public static boolean stable(String value){return version(value)!=null;}
    public static boolean newer(String candidate,String installed){
        long[] a=version(candidate),b=version(installed);if(a==null||b==null)return false;
        for(int i=0;i<3;i++){if(a[i]>b[i])return true;if(a[i]<b[i])return false;}return false;
    }
    private static long[] version(String text){
        if(text==null||!text.matches("v?[0-9]{1,8}\\.[0-9]{1,8}\\.[0-9]{1,8}"))return null;
        String[] numbers=text.replaceFirst("^v","").split("\\.");
        return new long[]{Long.parseLong(numbers[0]),Long.parseLong(numbers[1]),Long.parseLong(numbers[2])};
    }
    public static boolean apk(String name,String version){
        return name!=null&&version!=null&&name.matches("SadoiTojik-"+Pattern.quote(version.replaceFirst("^v",""))+"(?:-[A-Za-z0-9]+)*\\.apk")
            &&!name.toLowerCase(java.util.Locale.ROOT).matches(".*(unsigned|paid|mms|test).*");
    }
    public static boolean trusted(String url){
        try{
            URI uri=new URI(url);String host=uri.getHost();if(host==null)return false;
            host=host.toLowerCase(java.util.Locale.ROOT);
            return "https".equalsIgnoreCase(uri.getScheme())&&uri.getUserInfo()==null&&(uri.getPort()==-1||uri.getPort()==443)
                &&("github.com".equals(host)||"api.github.com".equals(host)||host.endsWith(".githubusercontent.com"));
        }catch(Exception ignored){return false;}
    }
    public static String checksum(String file,String listing){
        String result=null;
        for(String line:listing.split("\\r?\\n")){
            String trimmed=line.trim();if(trimmed.isEmpty())continue;
            String[] pieces=trimmed.split("\\s+",2);if(pieces.length!=2)continue;
            String name=pieces[1].startsWith("*")?pieces[1].substring(1):pieces[1];
            if(!name.equals(file))continue;
            if(!pieces[0].matches("[A-Fa-f0-9]{64}")||result!=null)throw new IllegalArgumentException("invalid_checksum");
            result=pieces[0].toLowerCase(java.util.Locale.ROOT);
        }
        if(result==null)throw new IllegalArgumentException("missing_checksum");return result;
    }
    private UpdatePolicy(){}
}
