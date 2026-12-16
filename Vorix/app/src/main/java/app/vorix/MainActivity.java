package app.vorix;

import android.app.Activity;
import android.content.Intent;
import android.net.VpnService;
import android.os.Bundle;
import android.graphics.Color;
import android.view.Gravity;
import android.view.View;
import android.widget.*;
import android.text.InputType;

public class MainActivity extends Activity {
    private EditText config;
    private TextView status;
    private static final int VPN_REQUEST = 701;

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(28,36,28,24);
        root.setBackgroundColor(Color.rgb(12,18,32));
        TextView logo = new TextView(this);
        logo.setText("VORIX");
        logo.setTextColor(Color.WHITE); logo.setTextSize(32); logo.setGravity(Gravity.CENTER);
        logo.setTypeface(null,1);
        root.addView(logo, new LinearLayout.LayoutParams(-1,90));
        TextView sub = new TextView(this);
        sub.setText("Secure connection manager");
        sub.setTextColor(Color.LTGRAY); sub.setGravity(Gravity.CENTER);
        root.addView(sub);
        status = new TextView(this); status.setText("آماده اتصال"); status.setTextColor(Color.WHITE);
        status.setGravity(Gravity.CENTER); status.setPadding(0,24,0,24); root.addView(status);
        config = new EditText(this);
        config.setHint("لینک VLESS / Trojan را وارد کنید");
        config.setHintTextColor(Color.GRAY); config.setTextColor(Color.WHITE);
        config.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        config.setMinLines(4); config.setGravity(Gravity.TOP);
        config.setBackgroundColor(Color.rgb(29,39,58));
        root.addView(config,new LinearLayout.LayoutParams(-1,0,1));
        Button connect = new Button(this); connect.setText("اتصال");
        root.addView(connect);
        Button stop = new Button(this); stop.setText("قطع اتصال");
        root.addView(stop);
        TextView note = new TextView(this);
        note.setText("کانفیگ‌های عمومی را فقط از منابع قابل اعتماد وارد کنید.");
        note.setTextColor(Color.LTGRAY); note.setPadding(0,18,0,0); root.addView(note);
        setContentView(root);
        connect.setOnClickListener(v -> {
            String link = config.getText().toString().trim();
            if (link.isEmpty()) { status.setText("ابتدا لینک کانفیگ را وارد کنید"); return; }
            Intent prep = VpnService.prepare(this);
            if (prep != null) startActivityForResult(prep, VPN_REQUEST);
            else startTunnel(link);
        });
        stop.setOnClickListener(v -> { stopService(new Intent(this, VorixVpnService.class)); status.setText("اتصال قطع شد"); });
    }
    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request,result,data);
        if(request==VPN_REQUEST && result==RESULT_OK) startTunnel(config.getText().toString().trim());
        else if(request==VPN_REQUEST) status.setText("مجوز VPN داده نشد");
    }
    private void startTunnel(String link) {
        Intent i = new Intent(this, VorixVpnService.class);
        i.setAction(VorixVpnService.ACTION_CONNECT); i.putExtra("link",link);
        if(android.os.Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i);
        status.setText("درخواست اتصال ارسال شد");
    }
}
