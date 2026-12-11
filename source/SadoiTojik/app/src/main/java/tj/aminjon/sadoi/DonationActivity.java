package tj.aminjon.sadoi;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.os.Bundle;
import android.view.View;
import android.widget.*;

/** Voluntary, manual donation instructions. Never initiates a transfer. */
public final class DonationActivity extends SimpleActivity {
    public static final String CARD_NUMBER="4444888816816155";
    public static final String CARD_DISPLAY="4444 8888 1681 6155";
    @Override public void onCreate(Bundle state){
        super.onCreate(state);page(tr("Донат — поддержать проект","Донат — дастгирии лоиҳа"));
        label(tr("Спасибо за поддержку","Ташаккур барои дастгирӣ"),true);
        label(tr("Все голоса и функции бесплатны. Донат добровольный: вы сами выбираете сумму, он не открывает дополнительных возможностей.","Ҳамаи овозҳо ва имкониятҳо ройгонанд. Донат ихтиёрӣ аст: маблағро худатон интихоб мекунед ва он имконияти иловагӣ намекушояд."),false);
        LinearLayout box=ScreenUi.card(this,body);box.addView(ScreenUi.text(this,"Alif",26,true));
        box.addView(ScreenUi.text(this,tr("Номер карты для перевода","Рақами корт барои интиқол"),18,false));
        TextView number=ScreenUi.text(this,CARD_DISPLAY,24,false);number.setTextDirection(View.TEXT_DIRECTION_LTR);number.setTextIsSelectable(true);
        number.setContentDescription(tr("Номер карты Alif: ","Рақами корти Alif: ")+"4 4 4 4, 8 8 8 8, 1 6 8 1, 6 1 5 5");box.addView(number);
        box.addView(ScreenUi.button(this,tr("Скопировать номер карты","Нусхабардории рақами корт"),true,()->{
            ((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Alif",CARD_NUMBER));notice(tr("Номер карты скопирован без пробелов","Рақами корт бе фосила нусхабардорӣ шуд"));
        }));
        label(tr("Скопируйте номер, откройте своё банковское приложение и выполните перевод. Перед подтверждением проверьте получателя и сумму. «Садои тоҷик» не списывает деньги и не проверяет поступление доната.","Рақамро нусхабардорӣ карда, барномаи бонкии худро кушоед ва интиқолро иҷро кунед. Пеш аз тасдиқ қабулкунанда ва маблағро санҷед. «Садои тоҷик» маблағ намегирад ва расидани донатро намесанҷад."),false);
    }
}
