package app.vorix;

import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import android.content.Intent;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.lang.reflect.InvocationHandler;

public final class VorixVpnService extends VpnService {
    public static final String ACTION_CONNECT = "app.vorix.CONNECT";
    public static final String ACTION_DISCONNECT = "app.vorix.DISCONNECT";
    private static final String CHANNEL = "vorix_vpn";
    private static final int NOTIFICATION_ID = 9;
    private ParcelFileDescriptor tun;
    private volatile boolean connecting = false;

    private String invoke(String method, JSONObject payload) throws Exception {
        Class<?> api = Class.forName("libXray.LibXray");
        Method call = api.getMethod("invoke", String.class);
        JSONObject request = new JSONObject();
        request.put("apiVersion", 3);
        request.put("method", method);
        request.put("payload", payload == null ? new JSONObject() : payload);
        return (String) call.invoke(null, request.toString());
    }

    private JSONObject invokeChecked(String method, JSONObject payload) throws Exception {
        JSONObject result = new JSONObject(invoke(method, payload));
        if (!result.optBoolean("success", false))
            throw new Exception(result.optString("error", method + " failed"));
        return result.optJSONObject("data") == null ? new JSONObject() : result.getJSONObject("data");
    }

    @Override public void onCreate() {
        super.onCreate();
        createChannel();
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        startForeground(NOTIFICATION_ID, notification("در حال آماده‌سازی"));
        if (intent != null && ACTION_DISCONNECT.equals(intent.getAction())) {
            disconnect();
            stopSelf();
            return START_NOT_STICKY;
        }
        if (intent != null && ACTION_CONNECT.equals(intent.getAction()) && !connecting) {
            connecting = true;
            String link = intent.getStringExtra("link");
            new Thread(() -> {
                try { connect(link); }
                catch (Exception e) {
                    Log.e("Vorix", "VPN startup failed", e);
                    updateNotification("اتصال ناموفق: " + e.getMessage());
                    disconnect();
                } finally { connecting = false; }
            }, "Vorix-Xray-Start").start();
        }
        return START_NOT_STICKY;
    }

    private void connect(String link) throws Exception {
        if (link == null || link.trim().isEmpty()) throw new Exception("لینک کانفیگ خالی است");
        updateNotification("در حال بررسی کانفیگ");
        JSONObject input = new JSONObject();
        input.put("text", link.trim());
        JSONObject converted = invokeChecked("convertShareLinksToXrayJson", input);
        JSONArray outbounds = converted.optJSONArray("outbounds");
        if (outbounds == null || outbounds.length() == 0) throw new Exception("کانفیگ خروجی معتبری ندارد");

        updateNotification("در حال ایجاد تونل امن");
        Builder builder = new Builder();
        builder.setSession("Vorix");
        builder.setMtu(1500);
        builder.addAddress("10.77.0.1", 30);
        builder.addRoute("0.0.0.0", 0);
        builder.addDnsServer("1.1.1.1");
        // Route IPv6 through the VPN too; this avoids leaking IPv6 outside the tunnel.
        builder.addAddress("fd77:77::1", 128);
        builder.addRoute("::", 0);
        builder.addDnsServer("2606:4700:4700::1111");
        tun = builder.establish();
        if (tun == null) throw new Exception("Android did not create the VPN interface");

        registerSocketProtector();
        JSONObject config = new JSONObject();
        config.put("log", new JSONObject().put("loglevel", "warning"));
        config.put("inbounds", new JSONArray().put(new JSONObject()
            .put("tag", "vorix-tun")
            .put("protocol", "tun")
            .put("settings", new JSONObject().put("name", "vorix-tun").put("mtu", 1500))));
        config.put("outbounds", outbounds);
        config.put("env", new JSONObject().put("xray", new JSONObject()
            .put("tun", new JSONObject().put("fd", tun.getFd()))));

        updateNotification("در حال راه‌اندازی موتور Xray");
        invokeChecked("runXray", new JSONObject().put("xrayJson", config.toString()));
        JSONObject state = invokeChecked("getXrayState", new JSONObject());
        if (!state.optBoolean("running", false)) throw new Exception("Xray did not enter running state");
        updateNotification("Vorix متصل است");
        Log.i("Vorix", "Xray started with Android TUN fd " + tun.getFd());
    }

    private void registerSocketProtector() throws Exception {
        Class<?> api = Class.forName("libXray.LibXray");
        Class<?> contract = Class.forName("libXray.DialerController");
        Object callback = Proxy.newProxyInstance(contract.getClassLoader(), new Class<?>[]{contract},
            (proxy, method, args) -> {
                if ("protectFd".equals(method.getName()) && args != null && args.length == 1)
                    return protect(((Number) args[0]).intValue());
                if ("toString".equals(method.getName())) return "VorixSocketProtector";
                if ("hashCode".equals(method.getName())) return System.identityHashCode(proxy);
                if ("equals".equals(method.getName())) return proxy == args[0];
                return false;
            });
        Method register = api.getMethod("registerDialerController", contract);
        register.invoke(null, callback);
    }

    private void disconnect() {
        try { invoke("stopXray", new JSONObject()); } catch (Exception e) { Log.w("Vorix", "Xray stop", e); }
        if (tun != null) {
            try { tun.close(); } catch (Exception ignored) {}
            tun = null;
        }
        updateNotification("اتصال قطع شد");
    }

    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel channel = new NotificationChannel(CHANNEL, "Vorix VPN", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(channel);
        }
    }

    private Notification notification(String message) {
        Notification.Builder builder = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        return builder.setContentTitle("Vorix").setContentText(message)
            .setSmallIcon(android.R.drawable.stat_sys_warning).setOngoing(true).build();
    }

    private void updateNotification(String message) {
        getSystemService(NotificationManager.class).notify(NOTIFICATION_ID, notification(message));
    }

    @Override public void onDestroy() {
        disconnect();
        stopForeground(true);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return super.onBind(intent); }
}
