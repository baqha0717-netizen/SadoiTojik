package tj.aminjon.sadoi;
/** RBJ low/high shelves (S=1), state continuous across chunks, dry bypass bit-exact. */
public final class ToneFilter {
 private static final class Shelf {
  final double b0,b1,b2,a1,a2;double x1,x2,y1,y2;
  Shelf(int rate,double f,int gain,boolean high){double A=Math.pow(10,gain/40.),w=2*Math.PI*Math.min(f,rate*.4)/rate,c=Math.cos(w),q=Math.sin(w)*Math.sqrt(2*A),b0,b1,b2,a0,a1,a2;
   if(high){b0=A*((A+1)+(A-1)*c+q);b1=-2*A*((A-1)+(A+1)*c);b2=A*((A+1)+(A-1)*c-q);a0=(A+1)-(A-1)*c+q;a1=2*((A-1)-(A+1)*c);a2=(A+1)-(A-1)*c-q;}
   else{b0=A*((A+1)-(A-1)*c+q);b1=2*A*((A-1)-(A+1)*c);b2=A*((A+1)-(A-1)*c-q);a0=(A+1)+(A-1)*c+q;a1=-2*((A-1)+(A+1)*c);a2=(A+1)+(A-1)*c-q;}
   this.b0=b0/a0;this.b1=b1/a0;this.b2=b2/a0;this.a1=a1/a0;this.a2=a2/a0;}
  double sample(double x){double y=b0*x+b1*x1+b2*x2-a1*y1-a2*y2;x2=x1;x1=x;y2=y1;y1=y;return y;}
 }
 private final Shelf low,high;private final double headroom,mix;private final boolean active;
 public ToneFilter(int rate,ToneSettings s){if(rate<8000||rate>192000)throw new IllegalArgumentException("sample_rate");active=s.active();low=active&&s.bass!=0?new Shelf(rate,220,s.bass,false):null;high=active&&s.brightness!=0?new Shelf(rate,2500,s.brightness,true):null;headroom=active?Math.pow(10,-Math.max(0,Math.max(s.bass,s.brightness))/20.):1;mix=active?s.contrast/100.:0;}
 public short sample(short input){if(!active)return input;double x=input/32768.;if(low!=null)x=low.sample(x);if(high!=null)x=high.sample(x);x*=headroom;if(mix>0){double dry=Math.max(-1,Math.min(1,x)),p=dry*Math.PI/2;x=dry+mix*(Math.sin(p+.1*Math.sin(p*4))-dry);}if(!Double.isFinite(x))throw new IllegalStateException("invalid_tone_sample");return (short)Math.max(-32768,Math.min(32767,Math.round(x*32768.)));}
}
