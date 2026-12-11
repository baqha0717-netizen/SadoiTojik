import tj.aminjon.sadoi.UiLocalePolicy;
import tj.aminjon.sadoi.UpdatePolicy;

public final class UiUpdatePolicyTest {
    private static int checks;
    private static void equal(Object expected,Object actual){checks++;if(!expected.equals(actual))throw new AssertionError(expected+" != "+actual);}
    public static void main(String[] ignored){
        equal("en",UiLocalePolicy.resolve("system","en-US"));
        equal("en",UiLocalePolicy.resolve("system","en-GB"));
        equal("ru",UiLocalePolicy.resolve("system","ru-RU"));
        equal("tg",UiLocalePolicy.resolve("system","tg-TJ"));
        equal("fa",UiLocalePolicy.resolve("system","fa-IR"));
        equal("fa",UiLocalePolicy.resolve("system","fa-AF"));
        equal("fa",UiLocalePolicy.resolve("system","FAS"));
        equal("tg",UiLocalePolicy.resolve("system","tgk-TJK"));
        equal("en",UiLocalePolicy.resolve("system","uz-UZ"));
        equal("en",UiLocalePolicy.resolve("system","zh-CN"));
        equal("ru",UiLocalePolicy.resolve("system","de-DE","ru-RU"));
        equal("en",UiLocalePolicy.resolve("system",(String[])null));
        equal("fa",UiLocalePolicy.resolve("fa","en-US"));
        equal("en",UiLocalePolicy.resolve("en","fa-IR"));
        equal("tg",UiLocalePolicy.resolve("tg","ru-RU"));
        equal("ru",UiLocalePolicy.resolve("ru","tg-TJ"));
        equal("en",UiLocalePolicy.resolve("invalid","en-US"));
        equal(true,UiLocalePolicy.rtl("fa"));equal(false,UiLocalePolicy.rtl("tg"));
        equal(true,UpdatePolicy.newer("v0.11.10","0.11.9"));
        equal(false,UpdatePolicy.newer("v0.11.8","0.11.9"));
        equal(false,UpdatePolicy.newer("v0.11.9","0.11.9"));
        equal(true,UpdatePolicy.newer("v1.0.0","0.99.99"));
        for(String invalid:new String[]{"v0.11.10-test","0.11","../0.11.10","0.11.9999999999",null})equal(false,UpdatePolicy.newer(invalid,"0.11.9"));
        equal(true,UpdatePolicy.apk("SadoiTojik-0.11.10-System-Language.apk","v0.11.10"));
        for(String name:new String[]{"SadoiTojik-0.11.10-UNSIGNED.apk","SadoiTojik-0.11.10-Paid.apk","../SadoiTojik-0.11.10.apk","SadoiTojik-0.11.9.apk","SadoiTojik-0.11.10-MMS.apk","other.apk"})equal(false,UpdatePolicy.apk(name,"v0.11.10"));
        for(String url:new String[]{"https://github.com/o/r/releases/download/v1/app.apk","https://api.github.com/repos/o/r/releases/latest","https://release-assets.githubusercontent.com/asset"})equal(true,UpdatePolicy.trusted(url));
        for(String url:new String[]{"http://github.com/asset","https://github.com.evil.example/asset","https://evil.example/asset","file:///tmp/app.apk","https://user@github.com/asset","https://github.com:8080/asset"})equal(false,UpdatePolicy.trusted(url));
        String hash="0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef";
        equal(hash,UpdatePolicy.checksum("app.apk",hash+"  app.apk\r\n"));
        equal(hash,UpdatePolicy.checksum("app.apk",hash.toUpperCase()+" *app.apk\n"));
        for(String invalid:new String[]{hash+"  another.apk", "bad  app.apk",hash+"  app.apk\n"+hash+"  app.apk"}){
            boolean rejected=false;try{UpdatePolicy.checksum("app.apk",invalid);}catch(IllegalArgumentException expected){rejected=true;}equal(true,rejected);
        }
        System.out.println("Locale and update policy checks passed: "+checks);
    }
}
