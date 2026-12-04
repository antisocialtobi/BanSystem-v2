package net.coalcube.bansystem.core.util;

import dev.dejvokep.boostedyaml.YamlDocument;
import net.coalcube.bansystem.core.BanSystem;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;

public class URLUtil {

    private final ConfigurationUtil configurationUtil;
    private final YamlDocument config;

    public URLUtil(ConfigurationUtil configurationUtil, YamlDocument config) {
        this.configurationUtil = configurationUtil;
        this.config = config;
    }

    private static String readAll(Reader rd) throws IOException {
        StringBuilder sb = new StringBuilder();
        int cp;
        while ((cp = rd.read()) != -1) {
            sb.append((char) cp);
        }
        return sb.toString();
    }

    private JSONObject readJsonFromUrl(String url) throws IOException, JSONException {
        try (InputStream is = new URL(url).openStream()) {
            BufferedReader rd = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            String jsonText = readAll(rd);
            return new JSONObject(jsonText);
        }
    }

    public boolean isVPN(String ip) throws IOException {
        if (!ip.equals("127.0.0.1") || !ip.equals(config.getString("VPN.serverIP"))) {
            if ("vpndetection".equalsIgnoreCase(config.getString("VPN.provider"))) {
                String apikey = config.getString("VPN.apikey");
                JSONObject answer = readJsonFromUrl("https://api.vpndetection.io/" + ip
                        + (apikey == null || apikey.isEmpty() ? "" : "?apikey=" + apikey));
                if (!answer.has("is_vpn")) {
                    // No flag means unknown, not clean: LoginListener then asks for an API key.
                    throw new IOException("VPNDetection hat kein VPN-Ergebnis geliefert");
                }
                return answer.getBoolean("is_vpn");
            }

            JSONObject jsonObject;

            if (config.getString("VPN.apikey").isEmpty()) {
                jsonObject = readJsonFromUrl("https://vpnapi.io/api/" + ip);
            } else {
                jsonObject = readJsonFromUrl("https://vpnapi.io/api/" + ip + "?key=" + config.getString("VPN.apikey"));
            }
            if (jsonObject.has("security")) {
                JSONObject structure = (JSONObject) jsonObject.get("security");
                if (structure.get("vpn").toString().equals("true"))
                    return true;
            } else {
                BanSystem.getInstance().sendConsoleMessage(configurationUtil.getMessage("prefix")
                        + "§cBei der VPN Abfrage ist ein Fehler aufgetreten: "
                        + jsonObject.getString("message"));
            }
            return false;
        }
        return false;
    }
}
