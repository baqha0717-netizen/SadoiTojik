import com.github.olga_yakovleva.rhvoice.*;
import tj.aminjon.sadoi.*;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

public final class WarmVoiceCacheTest {
    static int checks;
    static void check(boolean ok,String reason){checks++;if(!ok)throw new AssertionError(reason);}
    public static void main(String[] args)throws Exception{
        File out=new File(args[2]);out.mkdirs();AtomicInteger opens=new AtomicInteger();
        WarmVoiceCache.Factory factory=group->{opens.incrementAndGet();return AdditionalVoicesTest.open("original".equals(group)?args[0]:args[1],new File(out,"config-"+group));};
        WarmVoiceCache cache=new WarmVoiceCache(factory);
        boolean neuralRejected=false;try{cache.warm("Neural");}catch(IllegalArgumentException expected){neuralRejected=true;}check(neuralRejected,"neural model cannot enter legacy cache");
        for(String model:LanguagePolicy.ALL_MODELS)cache.warm(model);
        check(opens.get()==2,"exactly two native groups opened");
        Map<String,Integer> audio=new HashMap<>();long maxMs=0;
        for(int cycle=0;cycle<3;cycle++)for(String model:LanguagePolicy.ALL_MODELS){
            long start=System.nanoTime();cache.warm(model);maxMs=Math.max(maxMs,(System.nanoTime()-start)/1000000);
            cache.use(model,engine->{
                Set<String> names=new HashSet<>();for(VoiceInfo v:engine.getVoices())names.add(v.getName());
                check(names.contains(model),"correct compatible language group "+model);
                AdditionalVoicesTest.Audio pcm=AdditionalVoicesTest.speak(engine,model,"Салом, ҷаҳон!",1,1,Integer.MAX_VALUE);
                check(pcm.rate==24000&&pcm.pcm.size()>1000&&pcm.rms()>100,"warm voice produces real PCM "+model);
                audio.put(model,Arrays.hashCode(pcm.pcm.toByteArray()));
            });
        }
        check(opens.get()==2,"switching never closes or reopens groups");
        check(new HashSet<>(audio.values()).size()==3,"all three selected models produce different audio");
        cache.close();cache.close();boolean rejected=false;
        try{cache.warm("Firdavs");}catch(IllegalStateException expected){rejected=true;}
        check(rejected,"closed cache cannot reopen");
        AtomicBoolean fail=new AtomicBoolean(true);
        WarmVoiceCache retry=new WarmVoiceCache(group->{if("extra".equals(group)&&fail.getAndSet(false))throw new IOException("test load failure");return factory.open(group);});
        retry.warm("Firdavs");boolean failed=false;try{retry.warm("Firuz");}catch(IOException expected){failed=true;}
        check(failed,"load failure reported");retry.warm("Firuz");retry.warm("Firdavs");check(opens.get()==4,"failed group retry preserves other group");retry.close();
        WarmVoiceCache concurrent=new WarmVoiceCache(factory);
        CountDownLatch entered=new CountDownLatch(1),release=new CountDownLatch(1);AtomicReference<Throwable> error=new AtomicReference<>();
        Thread user=new Thread(()->{try{concurrent.use("Firdavs",engine->{entered.countDown();release.await();});}catch(Throwable e){error.set(e);}});user.start();
        check(entered.await(10,TimeUnit.SECONDS),"active engine acquired");
        Thread closer=new Thread(concurrent::close);closer.start();release.countDown();user.join(5000);closer.join(5000);
        check(!user.isAlive()&&!closer.isAlive()&&error.get()==null,"shutdown serializes safely with active native use");
        AtomicInteger parallelOpens=new AtomicInteger();
        WarmVoiceCache parallel=new WarmVoiceCache(group->{parallelOpens.incrementAndGet();return AdditionalVoicesTest.open("original".equals(group)?args[0]:args[1],new File(out,"parallel-"+group));});
        CountDownLatch go=new CountDownLatch(1);Thread[] workers=new Thread[2];AtomicReference<Throwable> parallelError=new AtomicReference<>();
        String[] models={"Firdavs","Firuz"};
        for(int i=0;i<2;i++){final String model=models[i];workers[i]=new Thread(()->{try{
            go.await();parallel.warm(model);
            for(int n=0;n<3;n++)parallel.use(model,engine->{AdditionalVoicesTest.Audio pcm=AdditionalVoicesTest.speak(engine,model,"Салом, ҷаҳон!",1,1,Integer.MAX_VALUE);if(pcm.rate!=24000||pcm.pcm.size()<1000)throw new AssertionError("parallel PCM");});
        }catch(Throwable e){parallelError.set(e);}});workers[i].start();}
        go.countDown();for(Thread worker:workers)worker.join(15000);
        check(!workers[0].isAlive()&&!workers[1].isAlive(),"parallel warm and native speech complete");
        check(parallelError.get()==null&&parallelOpens.get()==2,"independent native groups remain valid concurrently");parallel.close();
        System.out.println("PASS "+checks+" live native cache checks; repeated warm selection max_ms="+maxMs+"; opens before close=2");
    }
}
