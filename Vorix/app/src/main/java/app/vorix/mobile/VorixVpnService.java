package app.vorix.mobile;

import android.net.VpnService;
import android.content.Intent;
import android.os.IBinder;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.os.Build;

public final class VorixVpnService extends VpnService {
    private static final String CHANNEL = "vorix_vpn";
    @Override public void onCreate() { super.onCreate(); createChannel(); }
    private void createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel c = new NotificationChannel(CHANNEL, "Vorix VPN", NotificationManager.IMPORTANCE_LOW);
            getSystemService(NotificationManager.class).createNotificationChannel(c);
        }
    }
    @Override public int onStartCommand(Intent intent, int flags, int id) {
        Notification.Builder b = Build.VERSION.SDK_INT >= 26 ? new Notification.Builder(this, CHANNEL) : new Notification.Builder(this);
        b.setContentTitle("Vorix").setContentText("VPN service is preparing").setSmallIcon(android.R.drawable.stat_sys_warning).setOngoing(true);
        startForeground(1, b.build());
        // The native Xray engine is intentionally not reported as connected until its TUN integration is complete.
        return START_NOT_STICKY;
    }
    @Override public void onDestroy() { super.onDestroy(); stopForeground(true); }
    @Override public IBinder onBind(Intent intent) { return super.onBind(intent); }
}
