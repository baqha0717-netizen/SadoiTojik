package tj.aminjon.sadoi;

import android.app.Activity;
import android.os.Bundle;
import android.widget.*;

/** Shared accessible native Views for secondary settings pages. */
public abstract class SimpleActivity extends Activity {
    protected static final int BG=ScreenUi.BG,INK=ScreenUi.INK,MINT=ScreenUi.MINT;
    protected boolean tajik;protected LinearLayout body;
    @Override protected void attachBaseContext(android.content.Context base){super.attachBaseContext(UiLanguage.wrap(base));}
    protected String tr(String ru,String tg){return UiLanguage.text(this,ru,tg);}
    protected int dp(int n){return ScreenUi.dp(this,n);}
    @Override public void onCreate(Bundle state){super.onCreate(state);tajik=UiLanguage.tajik(this);}
    protected void page(String title){
        LinearLayout root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(BG);
        LinearLayout toolbar=new LinearLayout(this);toolbar.setGravity(android.view.Gravity.CENTER_VERTICAL);toolbar.setPadding(dp(16),dp(10),dp(20),dp(10));
        ImageButton back=new ImageButton(this);back.setImageResource(R.drawable.ic_back);back.setContentDescription(tr("Назад","Бозгашт"));back.setBackground(new android.graphics.drawable.RippleDrawable(android.content.res.ColorStateList.valueOf(0x447ee4cf),ScreenUi.shape(this,ScreenUi.RAISED,ScreenUi.LINE),null));back.setPadding(dp(14),dp(14),dp(14),dp(14));back.setOnClickListener(v->finish());
        LinearLayout.LayoutParams backSize=new LinearLayout.LayoutParams(dp(52),dp(52));backSize.setMarginEnd(dp(14));toolbar.addView(back,backSize);
        toolbar.addView(ScreenUi.text(this,title,24,true),new LinearLayout.LayoutParams(0,-2,1));root.addView(toolbar);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);body=new LinearLayout(this);body.setOrientation(1);body.setPadding(dp(20),0,dp(20),dp(24));scroll.addView(body);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));setContentView(root);ScreenUi.insets(root);
    }
    protected TextView label(String value,boolean heading){TextView t=ScreenUi.text(this,value,heading?24:18,heading);body.addView(t);return t;}
    protected Button button(String value,Runnable action){Button b=ScreenUi.button(this,value,false,action);body.addView(b);return b;}
    protected void notice(String value){Toast.makeText(this,value,Toast.LENGTH_LONG).show();}
}
