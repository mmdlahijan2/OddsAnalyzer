package app.vorix;

import android.net.VpnService;
import android.os.ParcelFileDescriptor;
import android.content.Intent;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;
import android.os.IBinder;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import org.json.JSONArray;
import org.json.JSONObject;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;

public final class VorixVpnService extends VpnService {
    public static final String ACTION_AUTO_CONNECT = "app.vorix.AUTO_CONNECT";
    public static final String ACTION_DISCONNECT = "app.vorix.DISCONNECT";
    private static final String CHANNEL = "vorix_vpn";
    private static final int NOTIFICATION_ID = 9;
    private ParcelFileDescriptor tun;
    private volatile boolean connecting = false;
    private volatile boolean connected = false;
    private final Handler healthHandler = new Handler(Looper.getMainLooper());
    private final Runnable healthCheck = new Runnable() {
        @Override public void run() {
            if (!connected || connecting) return;
            new Thread(() -> {
                if (!verifyTunnel() && connected) {
                    Log.w("Vorix", "Health probe failed; restarting automatic selection");
                    stopCoreAndTun();
                    connecting = true;
                    try { connectAutomatically(); }
                    catch (Exception e) {
                        updateNotification("اتصال مجدد ناموفق: " + safe(e.getMessage()));
                        disconnect();
                    } finally { connecting = false; }
                } else if (connected) {
                    healthHandler.postDelayed(healthCheck, 30L * 60L * 1000L);
                }
            }, "Vorix-Health-Check").start();
        }
    };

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
        if (intent != null && ACTION_AUTO_CONNECT.equals(intent.getAction()) && !connecting) {
            connecting = true;
            new Thread(() -> {
                try { connectAutomatically(); }
                catch (Exception e) {
                    Log.e("Vorix", "Auto connection failed", e);
                    updateNotification("اتصال ناموفق: " + safe(e.getMessage()));
                    disconnect();
                } finally { connecting = false; }
            }, "Vorix-Auto-Connect").start();
        }
        return START_NOT_STICKY;
    }

    private void connectAutomatically() throws Exception {
        updateNotification("در حال دریافت سرورهای عمومی");
        List<String> candidates = AutoConfigFetcher.fetch();
        if (candidates.isEmpty()) throw new Exception("هیچ سروری از منابع عمومی دریافت نشد؛ اتصال اینترنت را بررسی کنید");
        updateNotification(candidates.size() + " سرور دریافت شد؛ در حال آزمایش");
        Exception last = null;
        int tried = 0;
        for (String link : candidates) {
            tried++;
            updateNotification("آزمایش مسیر " + tried + " از " + candidates.size());
            try {
                connectOne(link);
                if (verifyTunnel()) {
                    connected = true;
                    updateNotification("Vorix متصل است · مسیر " + tried);
                    Log.i("Vorix", "Auto connected using candidate " + tried);
                    return;
                }
                throw new Exception("مسیر پاسخ اینترنتی نداد");
            } catch (Exception e) {
                last = e;
                Log.w("Vorix", "Candidate " + tried + " failed: " + e.getMessage());
                stopCoreAndTun();
            }
        }
        throw new Exception("هیچ‌یک از " + tried + " مسیر آزمایش‌شده وصل نشد" + (last == null ? "" : "؛ " + safe(last.getMessage())));
    }

    private void connectOne(String link) throws Exception {
        JSONObject input = new JSONObject();
        input.put("text", link.trim());
        JSONObject converted = invokeChecked("convertShareLinksToXrayJson", input);
        JSONArray outbounds = converted.optJSONArray("outbounds");
        if (outbounds == null || outbounds.length() == 0) throw new Exception("کانفیگ قابل استفاده نیست");

        Builder builder = new Builder();
        builder.setSession("Vorix");
        builder.setMtu(1500);
        builder.addAddress("10.77.0.1", 30);
        builder.addRoute("0.0.0.0", 0);
        builder.addDnsServer("1.1.1.1");
        builder.addAddress("fd77:77::1", 128);
        builder.addRoute("::", 0);
        builder.addDnsServer("2606:4700:4700::1111");
        tun = builder.establish();
        if (tun == null) throw new Exception("Android تونل VPN را ایجاد نکرد");
        registerSocketProtector();

        JSONObject config = new JSONObject();
        config.put("log", new JSONObject().put("loglevel", "warning"));
        config.put("inbounds", new JSONArray().put(new JSONObject()
            .put("tag", "vorix-tun").put("protocol", "tun")
            .put("settings", new JSONObject().put("name", "vorix-tun").put("mtu", 1500))));
        config.put("outbounds", outbounds);
        config.put("env", new JSONObject().put("xray", new JSONObject()
            .put("tun", new JSONObject().put("fd", tun.getFd()))));
        invokeChecked("runXray", new JSONObject().put("xrayJson", config.toString()));
        JSONObject state = invokeChecked("getXrayState", new JSONObject());
        if (!state.optBoolean("running", false)) throw new Exception("موتور Xray اجرا نشد");
    }

    private boolean verifyTunnel() {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL("https://www.gstatic.com/generate_204").openConnection();
            c.setConnectTimeout(7000);
            c.setReadTimeout(7000);
            c.setInstanceFollowRedirects(false);
            c.setUseCaches(false);
            c.setRequestProperty("Cache-Control", "no-cache");
            int code = c.getResponseCode();
            return code == 204 || (code >= 200 && code < 300);
        } catch (Exception e) {
            return false;
        } finally {
            if (c != null) c.disconnect();
        }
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
        api.getMethod("registerDialerController", contract).invoke(null, callback);
    }

    private void stopCoreAndTun() {
        try { invoke("stopXray", new JSONObject()); } catch (Exception e) { Log.w("Vorix", "Xray stop", e); }
        if (tun != null) {
            try { tun.close(); } catch (Exception ignored) {}
            tun = null;
        }
        connected = false;
    }

    private void disconnect() {
        stopCoreAndTun();
        updateNotification("اتصال قطع شد");
    }

    private String safe(String s) { return s == null ? "خطای نامشخص" : s; }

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