package cn.huangzhenyang.biliprogress;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.graphics.drawable.*;
import android.graphics.*;
class Ui {
    static final int ink=0xff143930,mint=0xffb2f5be,muted=0xff60766e,paper=0xfff3f6f1,green=0xff116650,white=Color.WHITE;
    final Context ctx;
    Ui(Context c){ctx=c;}
    int dp(int n){return Math.round(ctx.getResources().getDisplayMetrics().density*n);}
    GradientDrawable bg(int color,int radius){
        GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(dp(radius));return g;
    }
    LinearLayout box(int color,int pad,boolean row){
        LinearLayout b=new LinearLayout(ctx);b.setOrientation(row?0:1);b.setGravity(Gravity.CENTER_VERTICAL);
        b.setBackground(bg(color,18));b.setPadding(dp(pad),dp(pad),dp(pad),dp(pad));return b;
    }
    TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(ctx);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT_BOLD);t.setPadding(0,dp(4),0,dp(4));return t;
    }
    TextView button(String s,boolean primary,View.OnClickListener on){
        TextView t=label(s,15,primary?white:green,true);t.setGravity(Gravity.CENTER);t.setMinHeight(dp(46));
        t.setPadding(dp(11),dp(6),dp(11),dp(6));t.setBackground(bg(primary?green:0xffe2efe6,13));t.setOnClickListener(on);return t;
    }
    void add(LinearLayout parent,View child,int top){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(top);parent.addView(child,p);
    }
    void flex(LinearLayout row,View child){row.addView(child,new LinearLayout.LayoutParams(0,-2,1));}
    ProgressBar bar(){
        ProgressBar p=new ProgressBar(ctx,null,android.R.attr.progressBarStyleHorizontal);
        p.setMax(10000);p.setProgressTintList(android.content.res.ColorStateList.valueOf(mint));
        p.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xff41645a));return p;
    }
}
