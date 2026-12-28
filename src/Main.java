package cn.huangzhenyang.biliprogress;
import android.app.*;
import android.os.*;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.provider.Settings;
import android.net.Uri;

import org.json.*;

public class Main extends Activity {
    Ui u;LinearLayout page;TextView percent,stats,status,action,courseName,access;ProgressBar bar;
    Handler handler=new Handler(Looper.getMainLooper());
    EditText link;
    boolean busy;
    Course rendered;
    TextView manual,bind,follow;
    Runnable tick=new Runnable(){public void run(){
        update();
        if(FloatPanel.running)
            handler.postDelayed(this,1500);
    }};
    public void onCreate(Bundle b){
        super.onCreate(b);Library.init(this);u=new Ui(this);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(Ui.paper);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom());return i;});
        page=u.box(Ui.paper,20,false);scroll.addView(page);setContentView(scroll);
        draw();share(getIntent());
    }
    protected void onNewIntent(Intent i){super.onNewIntent(i);share(i);}
    void share(Intent i){
        if(Intent.ACTION_SEND.equals(i.getAction())){link.setText(i.getStringExtra(Intent.EXTRA_TEXT));importLink();}
    }
    protected void onResume(){super.onResume();tick.run();handler.postDelayed(this::update,600);}
    protected void onPause(){handler.removeCallbacks(tick);super.onPause();}
    void note(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    void add(View v,int top){u.add(page,v,top);}
    void draw(){
        page.removeAllViews();
        LinearLayout header=u.box(0,0,true);
        u.flex(header,u.label("学进度",28,Ui.ink,true));
        header.addView(u.button("课程  "+Library.all.size()+"  ▾",false,v->courses()));add(header,6);
        Course c=Library.active();
        rendered=c;
        LinearLayout card=u.box(Ui.ink,20,false);add(card,18);
        courseName=u.label(c==null?"添加你的第一门课程":c.title,17,Ui.white,true);
        courseName.setMaxLines(2);card.addView(courseName);
        percent=u.label("0.0%",42,Ui.mint,true);card.addView(percent);
        bar=u.bar();u.add(card,bar,2);
        stats=u.label("从哔哩哔哩分享视频到「学进度」\n也可以粘贴链接或手动录入。",14,Ui.white,false);u.add(card,stats,9);
        if(c!=null){
            action=u.button("",false,v->lessons(c));add(action,12);
            add(u.button("校准本讲进度",false,v->adjust(c,c.index)),8);
            manual=u.button("手动计时",false,v->{if(FloatPanel.instance!=null)FloatPanel.instance.toggleTimer();update();});
            add(manual,8);
            bind=u.button("绑定当前视频到本讲",false,v->{if(FloatPanel.instance!=null)FloatPanel.instance.bindCurrent();});
            add(bind,8);
        }
            follow=u.button("",true,v->settings(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
            add(follow,14);
            add(u.label("跟随模式只判断窗口所属应用，不读取页面内容。打开 B 站自动监听，切出或锁屏即停止。",13,Ui.muted,false),6);
            TextView toggle=u.button("",true,v->toggle());toggle.setTag("toggle");add(toggle,14);
            status=u.label("",13,Ui.muted,false);add(status,6);
            access=u.button("设置通知使用权",false,v->settings(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)));
            add(access,6);
        add(u.label("导入课程",18,Ui.ink,true),23);
        link=new EditText(this);link.setHint("视频分享链接或 BV 号");link.setTextSize(15);link.setSingleLine();
        link.setBackground(u.bg(Ui.white,12));link.setPadding(u.dp(14),u.dp(13),u.dp(14),u.dp(13));add(link,8);
        LinearLayout row=u.box(0,0,true);
        u.flex(row,u.button("从 B 站导入",true,v->importLink()));row.addView(new Space(this),u.dp(10),1);
        u.flex(row,u.button("手动录入",false,v->manual()));add(row,10);
        if(c==null)add(u.button("体验示例课程",false,v->{Course demo=Course.manual("示例 · 计算机组成原理\n60:00 第一讲 计算机概述\n30:00 第二讲 数据表示\n90:00 第三讲 存储系统\n60:00 第四讲 指令系统");demo.index=2;demo.list.get(0).seen=3600;demo.list.get(1).seen=1800;demo.current().seen=2700;choose(demo);}),10);
        else if(!c.current().bv.isEmpty())add(u.button("导入观看历史 JSON",false,v->history(c)),10);
        add(u.label("自动识别时显示整门课的播放位置，包含此前各讲时长。记录的已学时长按每讲最远位置累加，重看不重复。",13,Ui.muted,false),16);
        update();
    }
    void update(){
        Course c=Library.active();
        if(c!=rendered){String old=link.getText().toString();draw();link.setText(old);return;}
        if(c!=null){
            boolean live=FloatPanel.live==c.current(),saved=c.current().cursor>=0;
            long value=FloatPanel.shown(c),total=c.total(false);
            percent.setText(c.percent(value));bar.setProgress((int)(value*10000/total));
            stats.setText((live?"课程位置  ":saved?"上次位置  ":"已学  ")+Course.time(value)+"  /  "+Course.time(total)+"\n剩余  "+Course.time(total-value)+(saved?"    ·    记录已学  "+Course.time(c.total(true)):""));
            action.setText("第 "+(c.index+1)+" / "+c.list.size()+" 讲   ·   "+c.current().name+"   ▾\n"+Course.time(saved?c.current().cursor:c.current().seen)+" / "+Course.time(c.current().duration));
            FloatPanel service=FloatPanel.instance;
            manual.setVisibility(service==null?View.GONE:View.VISIBLE);
            manual.setText(service!=null&&service.timed!=null?"暂停手动计时":"手动计时 · 1×");
            bind.setVisibility(service!=null&&service.canBind?View.VISIBLE:View.GONE);
        }
        boolean enabled=Follow.connected!=null;
        boolean overlay=Settings.canDrawOverlays(this);
        follow.setText(enabled?"✓ 跟随 B 站已开启 · 管理无障碍服务":"开启跟随 B 站 · 前往无障碍服务");
        TextView toggle=page.findViewWithTag("toggle");
        toggle.setVisibility(enabled && overlay?View.GONE:View.VISIBLE);
        toggle.setText(!overlay?"授权显示在其他应用上层":FloatPanel.running?"关闭手动模式":"手动开启悬浮窗");
        boolean granted=Build.VERSION.SDK_INT>=27
            ?getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,Listener.class))
            :String.valueOf(Settings.Secure.getString(getContentResolver(),"enabled_notification_listeners")).contains(getPackageName()+"/");
        access.setText(granted?"✓  通知使用权已开启 · 管理权限":"开启自动记录 · 前往通知使用权");
        status.setTextColor(granted?Ui.muted:0xff99401c);
        String guide=granted?"已授权。开启悬浮窗后，在 B 站播放本课程即可自动记录。":"自动记录未开启。请在通知使用权列表打开「学进度」并点允许。应用只查询媒体会话。";
        if(enabled && granted && overlay)guide="已就绪 · 请打开 B 站播放课程。返回桌面后停止监听播放。";
        if(!overlay)guide="请先授权显示在其他应用上层。";
        status.setText(FloatPanel.running?(granted?FloatPanel.state:FloatPanel.state+" · "+guide):guide);
    }
    void settings(Intent i){try{startActivity(i);}catch(Exception e){note("请前往系统设置手动开启权限");}}
    void toggle(){
        Intent i=new Intent(this,FloatPanel.class);
        if(FloatPanel.running){stopService(i);handler.removeCallbacks(tick);handler.postDelayed(tick,300);}
        else if(!Settings.canDrawOverlays(this))settings(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
        else {startForegroundService(i);handler.removeCallbacks(tick);handler.postDelayed(tick,300);}
    }
    void choose(Course c){Library.select(c);FloatPanel.libraryChanged();draw();((ScrollView)page.getParent()).scrollTo(0,0);}
    void courses(){
        if(Library.all.isEmpty()){note("请先导入课程");return;}
        String[] a=new String[Library.all.size()];int k=0;
        for(Course c:Library.all)a[k++]=c.percent()+"   "+c.title;
        new AlertDialog.Builder(this).setTitle("切换课程").setItems(a,(d,i)->choose(Library.all.get(i))).show();
    }
    void lessons(Course c){
        String[] a=new String[c.list.size()];int k=0;
        for(Course.Lesson l:c.list)a[k++]=(l.seen==l.duration?"✓  ":"")+l.name+"\n"+Course.time(l.seen)+" / "+Course.time(l.duration);
        new AlertDialog.Builder(this).setTitle("选择当前讲次").setItems(a,(d,i)->{c.index=i;Library.save();FloatPanel.libraryChanged();update();}).show();
    }
    void adjust(Course c,int i){
        Course.Lesson l=c.list.get(i);
        EditText e=new EditText(this);e.setText(Course.time(l.seen));e.selectAll();
        new AlertDialog.Builder(this).setTitle("已看至 · 时:分:秒").setMessage("本讲共 "+Course.time(l.duration)).setView(e)
        .setPositiveButton("保存",(d,w)->{
            try{int n=Course.seconds(e.getText().toString());if(n>l.duration)throw new Exception();l.cursor=-1;l.seen=n;Library.save();update();}
            catch(Exception ex){note("时间格式错误或超出本讲时长");}
        }).setNeutralButton("本讲看完",(d,w)->{l.cursor=-1;l.seen=l.duration;Library.save();update();})
        .setNegativeButton("此前均看完",(d,w)->{for(int j=0;j<i;j++){Course.Lesson p=c.list.get(j);p.seen=p.duration;}Library.save();update();}).show();
    }
    void manual(){
        EditText e=new EditText(this);e.setMinLines(4);e.setHint("计算机网络\n45:00 第一讲\n1:20:00 第二讲");
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle("手动录入").setMessage("首行写课程名，之后每行写时长和讲名，用空格隔开。可只填一行总时长。").setView(e)
        .setPositiveButton("添加",null).setNegativeButton("取消",null).show();
        dialog.getButton(-1).setOnClickListener(v->{try{choose(Course.manual(e.getText().toString()));dialog.dismiss();}catch(Exception x){e.setError("请检查课程名和每行时长");}});
    }
    void history(Course c){
        EditText e=new EditText(this);e.setMaxLines(6);
        new AlertDialog.Builder(this).setTitle("导入观看历史").setMessage("粘贴已登录浏览器中 history/cursor 的 JSON 响应。仅更新本课程匹配的记录，无需 Cookie。").setView(e)
        .setNeutralButton("浏览器打开",(d,w)->settings(new Intent(Intent.ACTION_VIEW,Uri.parse("https://api.bilibili.com/x/web-interface/history/cursor?type=archive&ps=30"))))
        .setPositiveButton("导入",(d,w)->{try{int n=c.history(new JSONObject(e.getText().toString()));Library.save();update();note("更新了 "+n+" 条进度");}catch(Exception x){note("未找到记录，请检查登录状态和 JSON");}}).show();
    }
    void importLink(){
        if(busy)return;
        String s=link.getText().toString().trim();if(s.isEmpty()){link.setError("请粘贴链接");return;}
        busy=true;note("正在读取课程目录…");
        new Thread(()->{
            try{Course c=Course.fetch(s);runOnUiThread(()->{busy=false;if(!isDestroyed())choose(c);});}
            catch(Exception ex){runOnUiThread(()->{busy=false;note("导入失败："+ex.getMessage());});}
        }).start();
    }
}
