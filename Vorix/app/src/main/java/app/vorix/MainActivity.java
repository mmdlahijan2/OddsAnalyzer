package app.vorix;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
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
    private Button connect;
    private static final int VPN_REQUEST = 701;
    private static final String PREFS = "vorix_settings";
    private static final String CONFIG = "last_config";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        buildScreen();
        String saved = getSharedPreferences(PREFS, MODE_PRIVATE).getString(CONFIG, "");
        config.setText(saved);
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(24,30,24,22);
        root.setBackgroundColor(Color.rgb(10,16,29));

        TextView logo = new TextView(this);
        logo.setText("VORIX");
        logo.setTextColor(Color.WHITE);
        logo.setTextSize(34);
        logo.setGravity(Gravity.CENTER);
        logo.setTypeface(null,1);
        root.addView(logo,new LinearLayout.LayoutParams(-1,76));

        TextView sub = new TextView(this);
        sub.setText("PRIVATE CONNECTION");
        sub.setTextColor(Color.rgb(125,155,190));
        sub.setTextSize(11);
        sub.setGravity(Gravity.CENTER);
        root.addView(sub);

        status = new TextView(this);
        status.setText("●  آماده اتصال");
        status.setTextColor(Color.rgb(90,210,160));
        status.setTextSize(15);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0,26,0,20);
        root.addView(status);

        TextView label = new TextView(this);
        label.setText("کانفیگ اتصال");
        label.setTextColor(Color.WHITE);
        label.setTextSize(14);
        root.addView(label);

        config = new EditText(this);
        config.setHint("vless:// یا trojan://");
        config.setHintTextColor(Color.GRAY);
        config.setTextColor(Color.WHITE);
        config.setTextSize(13);
        config.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        config.setMinLines(5);
        config.setGravity(Gravity.TOP | Gravity.START);
        config.setPadding(14,14,14,14);
        config.setBackgroundColor(Color.rgb(25,35,53));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1,0,1);
        cp.topMargin = 10;
        cp.bottomMargin = 12;
        root.addView(config,cp);

        Button paste = new Button(this);
        paste.setText("چسباندن از حافظه");
        root.addView(paste,new LinearLayout.LayoutParams(-1,48));
        paste.setOnClickListener(v -> pasteConfig());

        connect = new Button(this);
        connect.setText("اتصال امن");
        root.addView(connect,new LinearLayout.LayoutParams(-1,54));
        connect.setOnClickListener(v -> requestConnect());

        Button stop = new Button(this);
        stop.setText("قطع اتصال");
        root.addView(stop,new LinearLayout.LayoutParams(-1,48));
        stop.setOnClickListener(v -> {
            Intent i = new Intent(this, VorixVpnService.class);
            i.setAction(VorixVpnService.ACTION_DISCONNECT);
            if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(i); else startService(i);
            setStatus("اتصال قطع شد", Color.LTGRAY);
            connect.setEnabled(true);
        });

        TextView foot = new TextView(this);
        foot.setText("بدون تبلیغات  •  نسخه آزمایشی");
        foot.setTextColor(Color.rgb(115,130,150));
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(0,14,0,0);
        root.addView(foot);
        setContentView(root);
    }

    private void pasteConfig() {
        ClipboardManager clipboard = (ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null && clipboard.hasPrimaryClip()) {
            ClipData.Item item = clipboard.getPrimaryClip().getItemAt(0);
            CharSequence value = item.coerceToText(this);
            if (value != null) config.setText(value.toString().trim());
        } else Toast.makeText(this,"حافظه خالی است",Toast.LENGTH_SHORT).show();
    }

    private boolean validLink(String link) {
        String lower = link.toLowerCase(java.util.Locale.ROOT);
        return lower.startsWith("vless://") || lower.startsWith("vmess://")
            || lower.startsWith("trojan://") || lower.startsWith("ss://");
    }

    private void requestConnect() {
        String link = config.getText().toString().trim();
        if (!validLink(link)) {
            setStatus("لینک پشتیبانی‌شده وارد کنید", Color.rgb(255,170,90));
            return;
        }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(CONFIG,link).apply();
        Intent prep = VpnService.prepare(this);
        if (prep != null) startActivityForResult(prep, VPN_REQUEST);
        else startTunnel(link);
    }

    @Override protected void onActivityResult(int request, int result, Intent data) {
        super.onActivityResult(request,result,data);
        if(request==VPN_REQUEST && result==RESULT_OK) startTunnel(config.getText().toString().trim());
        else if(request==VPN_REQUEST) setStatus("مجوز VPN داده نشد", Color.rgb(255,170,90));
    }

    private void startTunnel(String link) {
        connect.setEnabled(false);
        setStatus("در حال راه‌اندازی تونل…", Color.rgb(110,180,255));
        Intent i = new Intent(this, VorixVpnService.class);
        i.setAction(VorixVpnService.ACTION_CONNECT);
        i.putExtra("link",link);
        if(android.os.Build.VERSION.SDK_INT>=26) startForegroundService(i); else startService(i);
    }

    private void setStatus(String message, int color) {
        status.setText("●  " + message);
        status.setTextColor(color);
    }
}
