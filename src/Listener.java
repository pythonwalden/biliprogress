package cn.huangzhenyang.biliprogress;

public class Listener extends android.service.notification.NotificationListenerService {
    @Override public void onListenerConnected(){
        if(FloatPanel.instance!=null)FloatPanel.instance.watch();
    }
    @Override public void onListenerDisconnected(){
        if(FloatPanel.instance!=null)FloatPanel.instance.select(null);
    }
}
