package app.vorix;

import android.net.VpnService;
import android.net.IpPrefix;
import android.os.ParcelFileDescriptor;
import android.content.Intent;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import org.json.JSONObject;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;

public class VorixVpnService extends VpnService {
    public static final String ACTION_CONNECT="app.vorix.CONNECT";
    private static final String CHANNEL="vorix_vpn";
    private ParcelFileDescriptor tun;
    private boolean running=false;
    private String invoke(String method, JSONObject payload) throws Exception {
        Class<?> c=Class.forName("libXray.LibXray");
        Method m=c.getMethod("invoke",String.class);
        JSONObject req=new JSONObject(); req.put("apiVersion",3); req.put("method",method); req.put("payload",payload);
        return (String)m.invoke(null,req.toString());
    }
    @Override public int onStartCommand(Intent intent,int flags,int startId) {
        createChannel();
        startForeground(9, notification("در حال آماده‌سازی"));
        if(intent!=null && ACTION_CONNECT.equals(intent.getAction())) {
            new Thread(() -> connect(intent.getStringExtra("link"))).start();
        }
        return START_STICKY;
    }
    private void connect(String link) {
        try {
            JSONObject p=new JSONObject(); p.put("text",link);
            JSONObject converted=new JSONObject(invoke("convertShareLinksToXrayJson",p));
            if(!converted.optBoolean("success")) throw new Exception(converted.optString("error","Invalid config"));
            JSONObject data=converted.optJSONObject("data");
            if(data==null) throw new Exception("No outbound returned");
            JSONObject xray=data;
            // The TUN inbound and fd lifecycle must match the pinned libXray/Xray API.
            // Do not report a connected state until the native core confirms startup.
            Log.i("Vorix","Config parsed; native TUN startup requires validated inbound schema.");
            updateNotification("کانفیگ معتبر است؛ راه‌اندازی تونل در حال بررسی");
            stopSelf();
        } catch(Exception e) {
            Log.e("Vorix","Connection failed",e);
            updateNotification("خطا: "+e.getMessage());
            stopSelf();
        }
    }
    private void createChannel() {
        if(Build.VERSION.SDK_INT>=26) {
            NotificationChannel ch=new NotificationChannel(CHANNEL,"Vorix VPN",NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(ch);
        }
    }
    private Notification notification(String s) {
        if(Build.VERSION.SDK_INT>=26) return new Notification.Builder(this,CHANNEL).setContentTitle("Vorix").setContentText(s).setSmallIcon(android.R.drawable.stat_sys_warning).build();
        return new Notification.Builder(this).setContentTitle("Vorix").setContentText(s).setSmallIcon(android.R.drawable.stat_sys_warning).build();
    }
    private void updateNotification(String s) {
        getSystemService(NotificationManager.class).notify(9,notification(s));
    }
    @Override public void onDestroy() {
        try { invoke("stopXray",new JSONObject()); } catch(Exception ignored) {}
        if(tun!=null) try{tun.close();}catch(Exception ignored){}
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent intent){return super.onBind(intent);}
}
