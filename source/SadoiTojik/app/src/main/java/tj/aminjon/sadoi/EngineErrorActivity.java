package tj.aminjon.sadoi;

import android.app.AlertDialog;
import android.content.*;
import android.os.Bundle;
import android.widget.*;

/** Independent persistent engine error, never raw exception messages. */
public final class EngineErrorActivity extends SimpleActivity {
    private String error;
    @Override public void onCreate(Bundle state){super.onCreate(state);render();}
    private void render(){
        page(tr("Последняя ошибка движка","Хатои охирини синтезатор"));error=DiagnosticLog.lastError(this);
        if(error.isEmpty())label(tr("Сохранённых ошибок движка нет","Хатоҳои нигоҳдоштаи синтезатор нестанд"),true);
        else{
            label(tr("Последняя сохранённая ошибка","Хатои охирини нигоҳдошта"),true);
            TextView detail=label(error,false);detail.setTextIsSelectable(true);
            button(tr("Скопировать ошибку","Нусхабардории хато"),()->{((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("Sadoi Tojik engine error",error));notice(tr("Ошибка скопирована","Хато нусхабардорӣ шуд"));});
            button(tr("Очистить последнюю ошибку","Тоза кардани хатои охирин"),()->new AlertDialog.Builder(this).setTitle(tr("Очистить последнюю ошибку движка?","Хатои охирини синтезаторро тоза кунем? ")).setMessage(tr("Диагностический журнал и сохранённые TXT останутся.","Журнали ташхисӣ ва TXT-и нигоҳдошта боқӣ мемонанд.")).setNegativeButton(tr("Отмена","Бекор кардан"),null).setPositiveButton(tr("Очистить","Тоза кардан"),(d,w)->{DiagnosticLog.clearLastError(this);render();}).show());
        }
        label(tr("Здесь сохраняются время, этап, код ошибки, тип исключения и безопасные сведения о стеке. Сообщение исключения и прочитанный текст исключены. Обычный «Стоп» не считается ошибкой. Запись остаётся после перезапуска и не зависит от переключателя журнала.","Дар ин ҷо вақт, марҳила, рамзи хато, навъи истисно ва маълумоти бехатари стек нигоҳ дошта мешаванд. Паёми истисно ва матни хондашуда дохил намешаванд. «Ист»-и одӣ хато ҳисоб намешавад. Сабт баъди оғози дубора мемонад ва аз гузариши журнал вобаста нест."),false);
        label(tr("Сведения о сбоях приложения и возможных задержках интерфейса находятся в диагностическом журнале. После нативного сбоя Android 11+ может предоставить запись о завершении процесса; перехватить все сбои приложение не может.","Маълумоти хатои барнома ва таъхири эҳтимолии интерфейс дар журнали ташхисӣ аст. Баъди хатои қисми аслӣ Android 11+ метавонад сабти қатъи равандро диҳад; барнома ҳамаи хатоҳоро дошта наметавонад."),false);
        button(tr("Обновить","Нав кардан"),this::render);
        button(tr("Диагностический журнал","Журнали ташхисӣ"),()->JournalDialog.show(this));
    }
}
