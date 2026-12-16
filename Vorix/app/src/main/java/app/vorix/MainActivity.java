package app.vorix;

import android.app.Activity;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import android.content.res.ColorStateList;

public class MainActivity extends Activity {
    private static final int VPN_REQUEST = 701;
    private TextView status, detail;
    private Button connect, disconnect;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        buildScreen();
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(28, 42, 28, 28);
        root.setBackgroundColor(Color.rgb(8, 14, 27));

        TextView logo = new TextView(this);
        logo.setText("VORIX");
        logo.setTextColor(Color.WHITE);
        logo.setTextSize(38);
        logo.setTypeface(null, 1);
        logo.setGravity(Gravity.CENTER);
        root.addView(logo, new LinearLayout.LayoutParams(-1, 76));

        TextView sub = new TextView(this);
        sub.setText("SMART AUTO CONNECTION");
        sub.setTextColor(Color.rgb(116, 153, 198));
        sub.setTextSize(11);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        status = new TextView(this);
        status.setText("●  آماده اتصال خودکار");
        status.setTextColor(Color.rgb(77, 220, 165));
        status.setTextSize(16);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, 42, 0, 12);
        root.addView(status);

        detail = new TextView(this);
        detail.setText("Vorix سرورهای عمومی را بررسی می‌کند و بهترین مسیر قابل دسترس را انتخاب می‌کند.");
        detail.setTextColor(Color.rgb(167, 181, 202));
        detail.setTextSize(14);
        detail.setGravity(Gravity.CENTER);
        detail.setPadding(12, 4, 12, 30);
        root.addView(detail);

        connect = new Button(this);
        connect.setText("اتصال خودکار");
        connect.setTextSize(17);
        connect.setAllCaps(false);
        connect.setTextColor(Color.WHITE);
        connect.setBackgroundTintList(ColorStateList.valueOf(Color.rgb(37, 112, 220)));
        root.addView(connect, new LinearLayout.LayoutParams(-1, 58));
        connect.setOnClickListener(v -> requestConnect());

        disconnect = new Button(this);
        disconnect.setText("قطع اتصال");
        disconnect.setAllCaps(false);
        root.addView(disconnect, new LinearLayout.LayoutParams(-1, 50));
        disconnect.setOnClickListener(v -> stopVpn());

        TextView foot = new TextView(this);
        foot.setText("بدون تبلیغات  •  حالت خودکار");
        foot.setTextColor(Color.rgb(104, 120, 144));
        foot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams fp = new LinearLayout.LayoutParams(-1, -2);
        fp.topMargin = 30;
        root.addView(foot, fp);
        setContentView(root);
    }

    private void requestConnect() {
        Intent prep = VpnService.prepare(this);
        if (prep != null) startActivityForResult(prep, VPN_REQUEST);
        else startAuto();
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request, result, data);
        if (request == VPN_REQUEST && result == RESULT_OK) startAuto();
        else if (request == VPN_REQUEST) setStatus("مجوز VPN داده نشد", "برای اتصال باید مجوز VPN را تأیید کنید.", Color.rgb(255, 170, 90));
    }

    private void startAuto() {
        connect.setEnabled(false);
        setStatus("در حال دریافت فهرست سرورها…", "منابع عمومی بررسی و سرورهای قابل استفاده مرتب‌سازی می‌شوند.", Color.rgb(110, 180, 255));
        Intent i = new Intent(this, VorixVpnService.class);
        i.setAction(VorixVpnService.ACTION_AUTO_CONNECT);
        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
    }

    private void stopVpn() {
        Intent i = new Intent(this, VorixVpnService.class);
        i.setAction(VorixVpnService.ACTION_DISCONNECT);
        if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
        connect.setEnabled(true);
        setStatus("اتصال قطع شد", "برای اتصال دوباره دکمه اتصال خودکار را بزنید.", Color.LTGRAY);
    }

    private void setStatus(String title, String message, int color) {
        status.setText("●  " + title);
        status.setTextColor(color);
        detail.setText(message);
    }
}