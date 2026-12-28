package cn.huangzhenyang.biliprogress;

import android.app.*;
import android.content.*;
import android.media.*;
import android.media.session.*;
import android.media.session.MediaController;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import android.graphics.PixelFormat;
import java.util.*;

public class FloatPanel extends Service {
    static boolean running;
    static String state="正在检测播放状态";
    Handler handler=new Handler(Looper.getMainLooper());
    WindowManager wm;WindowManager.LayoutParams lp;
    LinearLayout root;
    TextView head;
    ProgressBar bar;
    Ui u;boolean dirty;
    static FloatPanel instance;
    static Course.Lesson live;
    static int position;
    static long shown(Course c){return c.current().cursor>=0?c.timeline(c.current().cursor):c.total(true);}
    String attempted="",pending="",error="";
    boolean resolving;
    long lastSave;
    String boundKey;Course.Lesson boundLesson;
    String candidate;boolean canBind;

    Course.Lesson timed;
    long started;
    int initial,last;
    void toggleTimer(){
        if(timed!=null){stepTimer();timed=null;if(dirty){Library.save();dirty=false;}}
        else{
            Course.Lesson l=Library.active().current();
            if(l.seen>=l.duration){toast("本讲已看完，请选择下一讲");return;}
            l.cursor=-1;dirty=true;timed=l;initial=last=l.seen;started=SystemClock.elapsedRealtime();
            boundKey=null;canBind=false;
            toast("手动按 1 倍速计时，暂停视频时请同步暂停计时");
        }
        handler.removeCallbacks(loop);loop.run();
    }
    void stepTimer(){
        if(timed!=Library.active().current() || timed.seen!=last){timed=null;return;}
        if(timed.advance(initial+(SystemClock.elapsedRealtime()-started)/1000))dirty=true;
        last=timed.seen;
        if(last>=timed.duration)timed=null;
    }
    private final Binder binder=new Binder();
    public IBinder onBind(Intent i){return binder;}
    private MediaSessionManager manager;
    private MediaController selected;
    private boolean listening;
    private PlaybackState playback;
    private MediaMetadata metadata;
    private Course.Lesson cached;
    private String cachedKey;
    private Thread worker;
    private long delay;
    private final MediaSessionManager.OnActiveSessionsChangedListener sessions=this::select;
    private final MediaController.Callback changes=new MediaController.Callback(){
        public void onPlaybackStateChanged(PlaybackState p){playback=p;refresh();}
        public void onMetadataChanged(MediaMetadata m){metadata=m;refresh();}
        public void onSessionDestroyed(){watch();}
    };
    void watch(){
        if(instance!=this)return;
        ComponentName access=new ComponentName(this,Listener.class);
        try{
            if(!listening){
                manager.addOnActiveSessionsChangedListener(sessions,access,handler);
                listening=true;
            }
            select(manager.getActiveSessions(access));
        }catch(SecurityException e){select(null);}
    }
    void select(List<MediaController> list){
        if(instance!=this)return;
        MediaController choice=null;
        if(list!=null)for(MediaController m:list){
            String pkg=m.getPackageName();
            if(!FollowPolicy.supported(pkg) || (Follow.foreground!=null && !pkg.equals(Follow.foreground)))continue;
            choice=m;
            PlaybackState p=m.getPlaybackState();
            if(p!=null && p.getState()==PlaybackState.STATE_PLAYING)break;
        }
        if(selected!=null)selected.unregisterCallback(changes);
        selected=choice;
        if(selected!=null)selected.registerCallback(changes,handler);
        playback=selected==null?null:selected.getPlaybackState();
        metadata=selected==null?null:selected.getMetadata();
        refresh();
    }
    static void libraryChanged(){
        if(instance!=null){instance.cached=null;instance.refresh();}
    }
    void refresh(){
        if(instance!=this)return;
        handler.removeCallbacks(loop);handler.post(loop);
    }
    private void manualNotification(){
        NotificationManager nm=getSystemService(NotificationManager.class);
        nm.createNotificationChannel(new NotificationChannel("study","学习悬浮窗",NotificationManager.IMPORTANCE_LOW));
        PendingIntent home=PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
        startForeground(8,new Notification.Builder(this,"study").setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle("学进度 · 悬浮窗已开启").setContentText("点按管理课程或关闭悬浮窗").setContentIntent(home).setOngoing(true).build());
    }
    public void onCreate(){
        super.onCreate();Library.init(this);
        if(!Settings.canDrawOverlays(this)){stopSelf();return;}
        manager=getSystemService(MediaSessionManager.class);
        u=new Ui(this);wm=getSystemService(WindowManager.class);
        lp=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,
            PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;
        lp.y=topOffset();
        root=u.box(0xa0102421,0,true);
        root.setPadding(u.dp(7),0,u.dp(6),0);
        bar=u.bar();bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0x80ffffff));
        root.addView(bar,u.dp(112),u.dp(12));
        head=u.label("",11,Ui.white,true);head.setIncludeFontPadding(false);
        head.setPadding(u.dp(6),0,0,0);head.setGravity(Gravity.CENTER);
        root.addView(head,-2,u.dp(17));
        root.setVisibility(View.INVISIBLE);
        try{instance=this;running=true;watch();}
        catch(WindowManager.BadTokenException|SecurityException ex){toast("悬浮窗权限不可用");stopSelf();}
    }
    void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    int topOffset(){
        android.util.DisplayMetrics m=new android.util.DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(m);
        int margin=(m.heightPixels-m.widthPixels*9/16)/2;
        return m.widthPixels>m.heightPixels && margin>=u.dp(35)?u.dp(17):u.dp(1);
    }
    public void onConfigurationChanged(android.content.res.Configuration conf){
        super.onConfigurationChanged(conf);
        if(running && root.getParent()!=null){lp.y=topOffset();wm.updateViewLayout(root,lp);}
    }
    void paint(){
        Course c=Library.active();
        boolean visible=c!=null && (live==c.current()||timed!=null);
        if(!visible){
            if(root.getParent()!=null)wm.removeViewImmediate(root);
            return;
        }
        if(root.getParent()==null){
            lp.y=topOffset();
            try{wm.addView(root,lp);}
            catch(WindowManager.BadTokenException|SecurityException e){state="无悬浮窗权限";return;}
            root.setVisibility(View.VISIBLE);
        }
        long value=shown(c);
        String label=c.percent(value);
        if(!label.contentEquals(head.getText()))head.setText(label);
        bar.setProgress((int)(value*10000/c.total(false)));
    }
    void bindCurrent(){
        if(canBind){boundKey=candidate;boundLesson=Library.active().current();toast("已绑定本讲");refresh();}
    }
    void resolve(String media,String name,String sub,String display,long duration){
        if(resolving || media==null || media.equals(attempted))return;
        attempted=media;error="";resolving=true;
        worker=new Thread(()->{
            Course result=null;
            try{
                if(media.matches("BV[a-zA-Z0-9]{10}"))result=Course.fetch(media);
                else if(media.matches("[1-9][0-9]{1,17}")){
                    String aid=media.endsWith("0")?media.substring(0,media.length()-1):media;
                    result=Course.byAid(aid);
                }
            }catch(Exception ignored){}
            Course found=result;
            handler.post(()->{
                if(instance!=this)return;
                worker=null;resolving=false;refresh();
                if(!media.equals(pending))return;
                if(found!=null && found.matchMedia(name,sub,display,duration)>=0){
                    Library.select(found);
                }else error="未找到匹配目录，请分享视频链接";
            });
        },"BiliDirectory");
        worker.start();
    }
    String read(){
        live=null;canBind=false;pending="";
        if(timed!=null){
            stepTimer();
            if(timed!=null)return "手动计时 · "+Course.time(last)+" / "+Course.time(timed.duration);
        }
        if(selected==null && Build.VERSION.SDK_INT>=27 && !getSystemService(NotificationManager.class).isNotificationListenerAccessGranted(new ComponentName(this,Listener.class)))
            return "通知使用权未开启，可手动计时";
        if(selected==null){boundKey=null;return "未检测到 B 站媒体会话";}
        MediaMetadata data=metadata;PlaybackState p=playback;
        if(data==null||p==null||p.getPosition()<0)return "B 站未提供元数据或播放位置";
        String name=data.getString(MediaMetadata.METADATA_KEY_TITLE);
        String subtitle=data.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
        String display=data.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
        if(name==null||name.trim().isEmpty())name=display;
        if(name==null||name.trim().isEmpty())name=subtitle;
        if(name==null||name.trim().isEmpty())return "B 站未提供视频标题";
        long duration=data.getLong(MediaMetadata.METADATA_KEY_DURATION);
        boolean playing=p.getState()==PlaybackState.STATE_PLAYING;
        if(!playing&&p.getState()!=PlaybackState.STATE_PAUSED)return "等待播放 · "+name;
        long pos=p.getPosition();
        if(playing&&p.getLastPositionUpdateTime()>0)
            pos+=(long)(Math.max(0,SystemClock.elapsedRealtime()-p.getLastPositionUpdateTime())*p.getPlaybackSpeed());
        Course c=Library.active();
        String media=data.getString(MediaMetadata.METADATA_KEY_MEDIA_ID);
        pending=media==null?"":media;
        candidate=name+"|"+subtitle+"|"+display+"|"+duration+"|"+media;
        if(!candidate.equals(boundKey)||c==null||boundLesson!=c.current())boundKey=null;
        boolean reuse=c!=null && cached==c.current() && candidate.equals(cachedKey);
        int i=boundKey!=null || reuse?c.index:-1;
        if(i<0){
            Course matched=null;
            for(Course other:Library.all){
                int index=other.matchMedia(name,subtitle,display,duration);
                if(index<0)continue;
                if(matched!=null){matched=null;i=-1;break;}
                matched=other;i=index;
            }
            if(matched!=null && matched!=c){c=matched;Library.select(c);}
        }
        if(i<0){
            canBind=c!=null&&duration>0&&Math.abs(duration/1000-c.current().duration)<=3;
            resolve(media,name,subtitle,display,duration);
            return (resolving?"正在获取目录":error.isEmpty()?"请分享视频链接":error)+" · "+name+" · "+Course.time(pos/1000);
        }
        if(c.index!=i){c.index=i;dirty=true;}
        cachedKey=candidate;cached=live=c.current();position=(int)Math.min(live.duration,pos/1000);
        if(live.remember(position))dirty=true;
        if(playing && position<live.duration){
            long cursor=c.timeline(0)*1000+pos;
            delay=FollowPolicy.delay(c.total(false),cursor,p.getPlaybackSpeed());
        }
        return (playing?"播放中  ":"已暂停  ")+Course.time(position)+"  ·  "+p.getPlaybackSpeed()+"×";
    }
    Runnable loop=new Runnable(){public void run(){
        if(instance!=FloatPanel.this)return;
        delay=0;
        try{state=read();}catch(SecurityException e){state="需开启通知使用权才能自动记录";}
        catch(RuntimeException e){state="媒体会话异常 · "+e.getClass().getSimpleName();}
        if(timed!=null)delay=1000;
        if(dirty && (delay==0||SystemClock.elapsedRealtime()-lastSave>=30000)){
            Library.save();dirty=false;lastSave=SystemClock.elapsedRealtime();
        }
        paint();
        if(delay>0)handler.postDelayed(this,delay);
    }};
    public int onStartCommand(Intent i,int flags,int id){
        manualNotification();
        if(Follow.connected!=null)stopSelf();
        return START_NOT_STICKY;
    }
    public void onDestroy(){
        handler.removeCallbacksAndMessages(null);
        if(worker!=null)worker.interrupt();
        if(listening)try{manager.removeOnActiveSessionsChangedListener(sessions);}catch(SecurityException ignored){}
        if(selected!=null)selected.unregisterCallback(changes);
        if(timed!=null)stepTimer();
        else if(live!=null && selected!=null && live==Library.active().current()){
            PlaybackState p=playback;
            if(p!=null && p.getState()==PlaybackState.STATE_PLAYING && p.getLastPositionUpdateTime()>0 && p.getPosition()>=0){
                long now=p.getPosition()+(long)(Math.max(0,SystemClock.elapsedRealtime()-p.getLastPositionUpdateTime())*p.getPlaybackSpeed());
                if(live.remember(now/1000))dirty=true;
            }
        }
        if(dirty)Library.save();
        if(root!=null && root.getParent()!=null)wm.removeViewImmediate(root);
        instance=null;live=null;running=false;super.onDestroy();
    }
}
