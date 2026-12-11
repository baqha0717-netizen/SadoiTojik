package tj.aminjon.sadoi;

import java.nio.file.*;
import java.util.*;

public final class RemovedVoiceTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception {
        Path root=Files.createTempDirectory("sadoi-cleanup-");
        Path files=root.resolve("files");Files.createDirectories(files);
        String old="rhvoice-elena-russian-050";
        for(String name:Arrays.asList(old,old+"-installing","rhvoice-config-"+old)){
            Path dir=files.resolve(name).resolve("nested");Files.createDirectories(dir);Files.write(dir.resolve("data"),new byte[]{1,2,3});
        }
        for(String name:Arrays.asList("rhvoice-firdavs-profile060","rhvoice-extra-profile060","dictionary","rhvoice-config-rhvoice-firdavs-profile060")){
            Path dir=files.resolve(name);Files.createDirectories(dir);Files.write(dir.resolve("keep"),new byte[]{4,5,6});
        }
        Path outside=root.resolve("outside");Files.createDirectories(outside);Files.write(outside.resolve("keep"),new byte[]{7});
        Files.createSymbolicLink(files.resolve(old).resolve("external"),outside);
        Path neural=files.resolve("neural-0100");Files.createDirectories(neural);Files.write(neural.resolve("tone_converter.onnx"),new byte[]{1,2,3});Files.createSymbolicLink(neural.resolve("outside"),outside);
        LegacyVoiceCleanup.remove(files.toFile());LegacyVoiceCleanup.remove(files.toFile());
        check(!Files.exists(neural),"neural model cache removed");check(Files.exists(outside.resolve("keep")),"neural symlink target preserved");
        Map<String,Object> retired=new HashMap<>();retired.put("voice",LanguagePolicy.NEURAL);check(SettingsSchema.validate(retired).get("voice").equals(LanguagePolicy.FIRDAVS),"retired voice backup selection migrated");
        for(String name:Arrays.asList(old,old+"-installing","rhvoice-config-"+old))check(!Files.exists(files.resolve(name)),"obsolete root removed");
        for(String name:Arrays.asList("rhvoice-firdavs-profile060","rhvoice-extra-profile060","dictionary","rhvoice-config-rhvoice-firdavs-profile060"))check(Arrays.equals(new byte[]{4,5,6},Files.readAllBytes(files.resolve(name).resolve("keep"))),"current data preserved");
        check(Files.exists(outside.resolve("keep")),"symlink target preserved");
        Files.createSymbolicLink(files.resolve(old),outside);LegacyVoiceCleanup.remove(files.toFile());
        check(!Files.exists(files.resolve(old),LinkOption.NOFOLLOW_LINKS)&&Files.exists(outside.resolve("keep")),"obsolete root symlink removed without following");
        Map<String,Object> oldBackup=new HashMap<>();oldBackup.put("ru_compat",true);oldBackup.put("reading_language",2);oldBackup.put("voice",LanguagePolicy.FIRUZ);oldBackup.put("rate",125);
        Map<String,Object> imported=SettingsSchema.validate(oldBackup);
        check(!imported.containsKey("ru_compat")&&!imported.containsKey("reading_language"),"old backup cannot revive removed modes");
        check(imported.get("voice").equals(LanguagePolicy.FIRUZ)&&imported.get("rate").equals(125),"old backup retains unrelated settings");
        check(!SettingsSchema.keys().contains("ru_compat")&&!SettingsSchema.keys().contains("reading_language"),"new exports exclude old modes");
        for(Object malformed:Arrays.asList(-1,3,1.5,"2",Double.NaN)){
            Map<String,Object> bad=new HashMap<>();bad.put("reading_language",malformed);boolean rejected=false;
            try{SettingsSchema.validate(bad);}catch(IllegalArgumentException e){rejected=true;}
            check(rejected,"invalid legacy mode rejected");
        }
        try(java.util.stream.Stream<Path> tree=Files.walk(root)){
            Iterator<Path> paths=tree.sorted(Comparator.reverseOrder()).iterator();while(paths.hasNext())Files.deleteIfExists(paths.next());
        }
        System.out.println("PASS "+checks+" removed voice cleanup/settings migration checks");
    }
}
