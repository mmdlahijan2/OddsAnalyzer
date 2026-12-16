package app.vorix.mobile;

import android.app.Activity;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private TextView status;
    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL); root.setPadding(28,48,28,28); root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setBackgroundColor(Color.rgb(10,16,30));
        TextView logo = new TextView(this); logo.setText("VORIX"); logo.setTextSize(34); logo.setTextColor(Color.WHITE); logo.setGravity(Gravity.CENTER);
        status = new TextView(this); status.setText("آماده اتصال"); status.setTextSize(16); status.setTextColor(Color.LTGRAY); status.setPadding(0,32,0,32);
        Button connect = new Button(this); connect.setText("اتصال"); connect.setOnClickListener(v -> requestVpn());
        Button disconnect = new Button(this); disconnect.setText("قطع اتصال"); disconnect.setOnClickListener(v -> { stopService(new Intent(this, VorixVpnService.class)); status.setText("اتصال قطع شد"); });
        root.addView(logo); root.addView(status); root.addView(connect); root.addView(disconnect); setContentView(root);
    }
    private void requestVpn() {
        Intent prepare = VpnService.prepare(this);
        if (prepare != null) startActivityForResult(prepare, 71); else onActivityResult(71, RESULT_OK, null);
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request,result,data);
        if (request == 71 && result == RESULT_OK) {
            Intent svc = new Intent(this, VorixVpnService.class);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(svc); else startService(svc);
            status.setText("مجوز VPN دریافت شد؛ آماده‌سازی موتور اتصال...");
        }
    }
}
