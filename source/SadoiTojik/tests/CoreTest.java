import tj.aminjon.sadoi.TajikText;
import tj.aminjon.sadoi.RobotSynth;
import java.io.*;
import java.util.*;

public final class CoreTest {
    private static int checks=0;
    private static void check(boolean value,String name){checks++;if(!value)throw new AssertionError(name);}
    private static byte[] pcm(String text,int rate,int pitch){
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        boolean result=new RobotSynth().speak(text,rate,pitch,(b,n)->{bytes.write(b,0,n);return true;},()->false);
        check(result,"complete "+rate+"/"+pitch);return bytes.toByteArray();
    }
    private static void wav(File target,byte[] pcm)throws Exception{
        try(DataOutputStream out=new DataOutputStream(new FileOutputStream(target))){
            out.writeBytes("RIFF");out.writeInt(Integer.reverseBytes(pcm.length+36));out.writeBytes("WAVEfmt ");
            out.writeInt(Integer.reverseBytes(16));out.writeShort(Short.reverseBytes((short)1));out.writeShort(Short.reverseBytes((short)1));
            out.writeInt(Integer.reverseBytes(22050));out.writeInt(Integer.reverseBytes(44100));out.writeShort(Short.reverseBytes((short)2));out.writeShort(Short.reverseBytes((short)16));
            out.writeBytes("data");out.writeInt(Integer.reverseBytes(pcm.length));out.write(pcm);
        }
    }
    public static void main(String[] args)throws Exception{
        check(TajikText.number(31).equals("сию як"),"31");check(TajikText.number(100).equals("сад"),"100");
        check(TajikText.normalize("14:30").equals("соат чордаҳу сӣ дақиқа"),"clock");
        check(TajikText.normalize("14:00").equals("соат расо чордаҳ"),"whole hour");
        check(TajikText.normalize("001").equals("сифр сифр як"),"leading zeros");
        check(TajikText.normalize("999999999999999999999999999").startsWith("нуҳ"),"long digits");
        check(TajikText.normalize("12.50%").equals("дувоздаҳ бутуну аз сад панҷоҳ фоиз"),"decimal percent");
        check(TajikText.normalize("и\u0304 у\u0304").equals("ӣ ӯ"),"Unicode NFC");
        String alphabet="абвгғдеёжзиӣйкқлмнопрстуӯфхҳчҷшъэюя";
        for(char letter:alphabet.toCharArray())check(TajikText.phones(""+letter).stream().anyMatch(p->p.symbol!='_'),"letter "+letter);
        String sample="Салом! Ин синтезатори нутқи тоҷикӣ аст. Соат 14:30. Қалам. Ғазал. Ҳаво. Ҷаҳон. Рӯз. Тоҷикӣ.";
        byte[] normal=pcm(sample,100,100),fast=pcm(sample,180,100),slow=pcm(sample,70,100),high=pcm(sample,100,150);
        check(fast.length<normal.length&&normal.length<slow.length,"rate changes duration");
        check(normal.length==high.length&&!Arrays.equals(normal,high),"pitch independent of duration");
        long squares=0;int peak=0;
        for(int i=0;i<normal.length;i+=2){int n=(short)((normal[i]&255)|(normal[i+1]<<8));peak=Math.max(peak,Math.abs(n));squares+=(long)n*n;}
        double rms=Math.sqrt(squares/(normal.length/2.0));
        check(peak>1000&&peak<=25000,"audible nonclipped signal");check(rms>200,"RMS");
        final int[] blocks={0};
        check(!new RobotSynth().speak(sample,100,100,(b,n)->{blocks[0]++;return true;},()->blocks[0]>=2),"cancellation");
        check(blocks[0]==2,"cancellation bounded");
        check(!new RobotSynth().speak(sample,100,100,(b,n)->false,()->false),"output rejection");
        check(pcm("",100,100).length<3000,"empty text bounded");
        for(int r:new int[]{50,100,250})for(int p:new int[]{50,100,200})check(pcm("Салом!",r,p).length>0,"limits");
        if(args.length>0){File dir=new File(args[0]);dir.mkdirs();wav(new File(dir,"SadoiTojik-Preview.wav"),normal);wav(new File(dir,"SadoiTojik-Slow.wav"),slow);}
        System.out.println("PASS "+checks+" checks; duration="+(normal.length/44100.0)+"s; peak="+peak+"; rms="+rms);
    }
}
