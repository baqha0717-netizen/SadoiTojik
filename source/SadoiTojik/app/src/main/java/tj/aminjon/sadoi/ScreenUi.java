package tj.aminjon.sadoi;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.RippleDrawable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.text.style.RelativeSizeSpan;
import android.text.style.StyleSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

/** Shared native design: wrapping text, visible focus and large touch targets. */
public final class ScreenUi {
    public static final int BG=0xff0b1422,CARD=0xff142234,RAISED=0xff1b3044,LINE=0xff38516a,INK=0xfff5f8fc,MUTED=0xffb8c8da,MINT=0xff7ee4cf,LAVENDER=0xffcbc5ff;
    public static int dp(Context c,int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    public static GradientDrawable shape(Context c,int color,int border){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(c,22));if(border!=0)d.setStroke(dp(c,1),border);return d;}
    public static TextView text(Context c,String value,int size,boolean heading){
        TextView t=new TextView(c);t.setText(value);t.setTextSize(size);t.setTextColor(heading?INK:MUTED);t.setPadding(0,dp(c,8),0,dp(c,8));t.setLineSpacing(dp(c,3),1);
        if(heading){t.setTypeface(null,Typeface.BOLD);t.setAccessibilityHeading(true);}return t;
    }
    public static Button button(Context c,String label,boolean primary,Runnable action){
        Button b=new Button(c);b.setText(label);b.setTextSize(18);b.setAllCaps(false);b.setMinHeight(dp(c,60));b.setMinimumWidth(0);b.setMinWidth(0);b.setSingleLine(false);b.setLineSpacing(dp(c,2),1);
        b.setTextColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{MUTED,primary?BG:INK}));
        GradientDrawable fill=shape(c,primary?MINT:RAISED,0);
        fill.setColor(new ColorStateList(new int[][]{{-android.R.attr.state_enabled},{}},new int[]{RAISED,primary?MINT:RAISED}));
        fill.setStroke(dp(c,1),new ColorStateList(new int[][]{{android.R.attr.state_focused},{}},new int[]{MINT,primary?MINT:LINE}));
        b.setBackground(new RippleDrawable(ColorStateList.valueOf(primary?0x330b1422:0x447ee4cf),fill,null));
        b.setPadding(dp(c,18),dp(c,14),dp(c,18),dp(c,14));b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(c,8);lp.bottomMargin=dp(c,4);b.setLayoutParams(lp);return b;
    }
    public static Button row(Context c,String title,String detail,int icon,Runnable action){
        Button b=button(c,title,false,action);String value=title+(detail.isEmpty()?"":"\n"+detail);SpannableString styled=new SpannableString(value);
        styled.setSpan(new StyleSpan(Typeface.BOLD),0,title.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        if(!detail.isEmpty()){
            styled.setSpan(new RelativeSizeSpan(.84f),title.length()+1,value.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
            styled.setSpan(new ForegroundColorSpan(MUTED),title.length()+1,value.length(),Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
        b.setText(styled);b.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);b.setMinHeight(dp(c,78));
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(icon,0,R.drawable.ic_chevron,0);b.setCompoundDrawablePadding(dp(c,12));
        b.setContentDescription(title+(detail.isEmpty()?"":". "+detail));return b;
    }
    public static LinearLayout card(Context c,LinearLayout parent){
        LinearLayout box=new LinearLayout(c);box.setOrientation(1);box.setPadding(dp(c,16),dp(c,14),dp(c,16),dp(c,16));box.setBackground(shape(c,CARD,0xff293e53));
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.topMargin=dp(c,16);parent.addView(box,lp);return box;
    }
    public static void section(Context c,LinearLayout parent,String number,String title){
        LinearLayout row=new LinearLayout(c);row.setGravity(Gravity.CENTER_VERTICAL);row.setPadding(0,0,0,dp(c,6));
        TextView badge=text(c,number,13,false);badge.setTextColor(MINT);badge.setTypeface(null,Typeface.BOLD);badge.setGravity(Gravity.CENTER);badge.setBackground(shape(c,0xff203d47,0));
        LinearLayout.LayoutParams badgeSize=new LinearLayout.LayoutParams(dp(c,36),dp(c,36));badgeSize.setMarginEnd(dp(c,12));row.addView(badge,badgeSize);badge.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_NO);
        TextView name=text(c,title,21,true);row.addView(name,new LinearLayout.LayoutParams(0,-2,1));parent.addView(row);
    }
    public static Switch toggle(Context c,String label,boolean checked,android.widget.CompoundButton.OnCheckedChangeListener listener){
        Switch b=new Switch(c);b.setText(label);b.setTextSize(18);b.setTextColor(INK);b.setMinHeight(dp(c,68));b.setPadding(0,dp(c,10),0,dp(c,10));b.setSwitchPadding(dp(c,14));
        b.setThumbTintList(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{MINT,MUTED}));b.setChecked(checked);b.setOnCheckedChangeListener(listener);return b;
    }
    public static void radio(Context c,RadioButton b){
        b.setTextColor(INK);b.setTextSize(21);b.setButtonTintList(ColorStateList.valueOf(MINT));b.setMinHeight(dp(c,68));b.setPadding(dp(c,12),dp(c,12),dp(c,12),dp(c,12));b.setCompoundDrawablePadding(dp(c,10));
        GradientDrawable d=shape(c,RAISED,LINE);d.setColor(new ColorStateList(new int[][]{{android.R.attr.state_checked},{}},new int[]{0xff203d47,RAISED}));
        d.setStroke(dp(c,1),new ColorStateList(new int[][]{{android.R.attr.state_checked},{android.R.attr.state_focused},{}},new int[]{MINT,MINT,LINE}));b.setBackground(new RippleDrawable(ColorStateList.valueOf(0x337ee4cf),d,null));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(c,8);b.setLayoutParams(p);
    }
    public static void navigation(Context c,Button button,boolean selected){
        button.setBackgroundTintList(null);button.setCompoundDrawableTintList(ColorStateList.valueOf(selected?MINT:MUTED));
        GradientDrawable fill=shape(c,selected?0xff203d47:CARD,0);
        fill.setStroke(dp(c,1),new ColorStateList(new int[][]{{android.R.attr.state_focused},{}},new int[]{MINT,selected?MINT:CARD}));
        button.setBackground(new RippleDrawable(ColorStateList.valueOf(0x447ee4cf),fill,null));
    }
    public static void insets(View root){root.setLayoutDirection(UiLocalePolicy.rtl(UiLanguage.language(root.getContext()))?View.LAYOUT_DIRECTION_RTL:View.LAYOUT_DIRECTION_LTR);root.setOnApplyWindowInsetsListener((v,i)->{v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});root.requestApplyInsets();}
    private ScreenUi(){}
}
