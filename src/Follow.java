package cn.huangzhenyang.biliprogress;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.*;
import android.os.*;
import android.provider.Settings;
import android.view.accessibility.AccessibilityEvent;
import java.util.Objects;

/** No view-tree access. Only a supported foreground package is kept in memory. */
public final class Follow extends AccessibilityService {
    static Follow connected;
    static String foreground;
    private boolean bound, registered;
    private final ServiceConnection connection = new ServiceConnection() {
        public void onServiceConnected(ComponentName name, IBinder service) {}
        public void onServiceDisconnected(ComponentName name) {}
    };
    private final BroadcastReceiver screen = new BroadcastReceiver() {
        public void onReceive(Context context, Intent intent) { switchTo(null); }
    };

    @Override protected void onServiceConnected() {
        connected=this;
        stopService(new Intent(this,FloatPanel.class));
        if(!registered){
            registerReceiver(screen,new IntentFilter(Intent.ACTION_SCREEN_OFF));
            registered=true;
        }
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event) {
        if(event.getEventType()!=AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED)return;
        CharSequence pkg=event.getPackageName();
        if(pkg==null)return;
        String name=pkg.toString();
        // Xiaomi's floating controls emit generic view events after the activity transition.
        if(FollowPolicy.transientView(String.valueOf(event.getClassName())))return;
        if(!FollowPolicy.supported(name)){switchTo(null);return;}
        if(name.equals(foreground))return;
        switchTo(FollowPolicy.target(name,getSystemService(PowerManager.class).isInteractive(),
            !getSystemService(KeyguardManager.class).isKeyguardLocked(),Settings.canDrawOverlays(this)));
    }
    private void switchTo(String target){
        if(Objects.equals(foreground,target))return;
        foreground=target;
        if(target==null){
            if(bound){unbindService(connection);bound=false;}
        }else if(!bound){
            bound=bindService(new Intent(this,FloatPanel.class),connection,BIND_AUTO_CREATE);
            if(!bound)foreground=null;
        }else if(FloatPanel.instance!=null)FloatPanel.instance.watch();
    }
    @Override public void onInterrupt(){switchTo(null);}
    private void release(){
        switchTo(null);
        if(registered){unregisterReceiver(screen);registered=false;}
        if(connected==this)connected=null;
    }
    @Override public boolean onUnbind(Intent intent){release();return super.onUnbind(intent);}
    @Override public void onDestroy(){release();super.onDestroy();}
}
