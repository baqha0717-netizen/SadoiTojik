package tj.aminjon.sadoi;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;
import org.json.*;

/** No account tokens, document text or speech data are sent to GitHub. */
public final class GitHubUpdates {
    public static final class Failure extends IOException {public final String code;Failure(String code){super(code);this.code=code;}}
    public static final class Release {
        public final String tag,name,notes,apkUrl,sumsUrl,checksum;public final long size;
        Release(String tag,String name,String notes,String apkUrl,String sumsUrl,long size,String checksum){this.tag=tag;this.name=name;this.notes=notes;this.apkUrl=apkUrl;this.sumsUrl=sumsUrl;this.size=size;this.checksum=checksum;}
    }
    public interface Progress {void update(long done,long total);}
    private static HttpURLConnection open(String address)throws IOException{
        for(int redirect=0;redirect<6;redirect++){
            if(!UpdatePolicy.trusted(address))throw new Failure("untrusted_url");
            HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection();
            c.setInstanceFollowRedirects(false);c.setConnectTimeout(10000);c.setReadTimeout(20000);
            c.setRequestProperty("User-Agent","SadoiTojik/"+AppVersion.NAME);c.setRequestProperty("Accept","application/vnd.github+json");
            int status=c.getResponseCode();
            if(status==301||status==302||status==303||status==307||status==308){String next=c.getHeaderField("Location");c.disconnect();if(next==null)throw new Failure("network");address=new URL(new URL(address),next).toString();continue;}
            if(status!=200){c.disconnect();throw new Failure(status==404?"private_or_missing":status==403||status==429?"rate_limit":"network");}
            return c;
        }throw new Failure("network");
    }
    private static String text(String url,int limit)throws IOException{
        HttpURLConnection c=open(url);
        try(InputStream in=c.getInputStream();ByteArrayOutputStream out=new ByteArrayOutputStream()){
            byte[] bytes=new byte[8192];int n;
            while((n=in.read(bytes))!=-1){if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();if(out.size()+n>limit)throw new Failure("metadata");out.write(bytes,0,n);}
            return new String(out.toByteArray(),StandardCharsets.UTF_8);
        }finally{c.disconnect();}
    }
    public static Release check()throws IOException{
        try{
            JSONObject json=new JSONObject(text(UpdatePolicy.API,1024*1024));String tag=json.getString("tag_name");
            if(json.optBoolean("draft")||json.optBoolean("prerelease"))throw new Failure("metadata");
            if(!UpdatePolicy.stable(tag))throw new Failure("metadata");
            if(!UpdatePolicy.newer(tag,AppVersion.NAME))return null;
            JSONArray assets=json.getJSONArray("assets");JSONObject apk=null,sums=null;
            for(int i=0;i<assets.length();i++){
                JSONObject a=assets.getJSONObject(i);String name=a.getString("name");
                if(UpdatePolicy.apk(name,tag)){if(apk!=null)throw new Failure("metadata");apk=a;}
                if("SHA256SUMS.txt".equals(name)){if(sums!=null)throw new Failure("metadata");sums=a;}
            }
            if(apk==null||sums==null)throw new Failure("metadata");
            long size=apk.getLong("size");String name=apk.getString("name"),url=apk.getString("browser_download_url"),sumUrl=sums.getString("browser_download_url");
            if(size<=0||size>UpdatePolicy.MAX_APK||!UpdatePolicy.trusted(url)||!UpdatePolicy.trusted(sumUrl))throw new Failure("metadata");
            String hash=UpdatePolicy.checksum(name,text(sumUrl,128*1024));
            String digest=apk.optString("digest","");if(!digest.isEmpty()&&!digest.equalsIgnoreCase("sha256:"+hash))throw new Failure("checksum");
            String notes=json.optString("body","");if(notes.length()>16000)notes=notes.substring(0,16000);
            return new Release(tag,name,notes,url,sumUrl,size,hash);
        }catch(JSONException|IllegalArgumentException error){throw new Failure("metadata");}
    }
    private static String hex(byte[] bytes){StringBuilder b=new StringBuilder();for(byte value:bytes)b.append(String.format(Locale.ROOT,"%02x",value&255));return b.toString();}
    public static File download(Context context,Release release,Progress progress)throws Exception{
        File directory=new File(context.getCacheDir(),"updates");if(!directory.isDirectory()&&!directory.mkdirs())throw new Failure("storage");
        File temporary=new File(directory,"download.tmp"),target=new File(directory,"verified-update.apk");
        temporary.delete();target.delete();HttpURLConnection c=open(release.apkUrl);
        try{
            MessageDigest digest=MessageDigest.getInstance("SHA-256");long count=0,last=0;
            try(InputStream in=c.getInputStream();OutputStream out=new FileOutputStream(temporary)){
                byte[] bytes=new byte[32768];int n;
                while((n=in.read(bytes))!=-1){
                    if(Thread.currentThread().isInterrupted())throw new InterruptedIOException();count+=n;
                    if(count>release.size)throw new Failure("checksum");digest.update(bytes,0,n);out.write(bytes,0,n);
                    long now=android.os.SystemClock.elapsedRealtime();if(now-last>300){progress.update(count,release.size);last=now;}
                }
            }
            if(count!=release.size||!hex(digest.digest()).equals(release.checksum))throw new Failure("checksum");
            validatePackage(context,temporary);
            if(!temporary.renameTo(target))throw new Failure("storage");progress.update(count,release.size);return target;
        }finally{c.disconnect();temporary.delete();}
    }
    static void validatePackage(Context context,File apk)throws Exception{
        PackageManager manager=context.getPackageManager();
        PackageInfo current=manager.getPackageInfo(context.getPackageName(),PackageManager.GET_SIGNING_CERTIFICATES);
        PackageInfo next=manager.getPackageArchiveInfo(apk.getAbsolutePath(),PackageManager.GET_SIGNING_CERTIFICATES);
        if(next==null||!context.getPackageName().equals(next.packageName)||next.getLongVersionCode()<=current.getLongVersionCode())throw new Failure("package");
        if(current.signingInfo==null||next.signingInfo==null)throw new Failure("signature");
        Set<String> a=new HashSet<>(),b=new HashSet<>();MessageDigest hash=MessageDigest.getInstance("SHA-256");
        for(Signature s:current.signingInfo.getApkContentsSigners())a.add(hex(hash.digest(s.toByteArray())));
        for(Signature s:next.signingInfo.getApkContentsSigners())b.add(hex(hash.digest(s.toByteArray())));
        if(a.isEmpty()||!a.equals(b))throw new Failure("signature");
    }
    private GitHubUpdates(){}
}
