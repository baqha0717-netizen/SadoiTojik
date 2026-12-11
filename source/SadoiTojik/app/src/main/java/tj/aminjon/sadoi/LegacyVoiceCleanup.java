package tj.aminjon.sadoi;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

/** Delete only exact obsolete app-private roots, without following symbolic links. */
public final class LegacyVoiceCleanup {
    public static void remove(File appFiles)throws IOException {
        String root="rhvoice-elena-russian-050";
        for(String name:Arrays.asList(root,root+"-installing","rhvoice-config-"+root,"neural-0100")){
            Path target=appFiles.toPath().resolve(name);
            if(!Files.exists(target,LinkOption.NOFOLLOW_LINKS))continue;
            try(Stream<Path> tree=Files.walk(target)){
                Iterator<Path> paths=tree.sorted(Comparator.reverseOrder()).iterator();
                while(paths.hasNext())Files.deleteIfExists(paths.next());
            }
        }
    }
    private LegacyVoiceCleanup(){}
}
