package app.vorix;

import android.util.Base64;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

final class AutoConfigFetcher {
    private static final String[] FEEDS = new String[] {
        "https://raw.githubusercontent.com/patterniha/Free-Configs/main/configs.txt",
        "https://cdn.jsdelivr.net/gh/patterniha/Free-Configs@main/configs.txt",
        "https://raw.githubusercontent.com/mhammaddawudi/freeport/configs/alive.txt",
        "https://cdn.jsdelivr.net/gh/mhammaddawudi/freeport@configs/alive.txt",
        "https://fastly.jsdelivr.net/gh/mhammaddawudi/freeport@configs/alive.txt"
    };

    static List<String> fetch() {
        Set<String> unique = new LinkedHashSet<>();
        for (String endpoint : FEEDS) {
            HttpURLConnection c = null;
            try {
                c = (HttpURLConnection) new URL(endpoint).openConnection();
                c.setConnectTimeout(7000);
                c.setReadTimeout(9000);
                c.setRequestProperty("User-Agent", "Vorix-Android/1.1");
                c.setRequestProperty("Accept", "text/plain,*/*");
                int code = c.getResponseCode();
                if (code < 200 || code >= 300) continue;
                try (BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        String s = line.trim();
                        if (s.startsWith("vless://") || s.startsWith("trojan://") || s.startsWith("vmess://") || s.startsWith("ss://")) {
                            if (s.length() < 4096) unique.add(s);
                        }
                    }
                }
            } catch (Exception ignored) {
            } finally {
                if (c != null) c.disconnect();
            }
            if (unique.size() >= 80) break;
        }
        return new ArrayList<>(unique);
    }
}