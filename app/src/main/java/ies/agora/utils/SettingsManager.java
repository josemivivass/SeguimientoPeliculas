package ies.agora.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import androidx.appcompat.app.AppCompatDelegate;

public class SettingsManager {
    private static final String PREF_NAME = "AppPrefs";
    private final SharedPreferences prefs;
    private final Context context;

    public SettingsManager(Context context) {
        this.context = context;
        this.prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void saveName(String name) { prefs.edit().putString("user_name", name).apply(); }
    public String getName() { return prefs.getString("user_name", ""); }

    public void saveLanguage(String lang) { prefs.edit().putString("app_lang", lang).apply(); }
    public String getLanguage() { return prefs.getString("app_lang", "es-ES"); }

    public void saveWifiOnly(boolean wifiOnly) { prefs.edit().putBoolean("wifi_only", wifiOnly).apply(); }
    public boolean isWifiOnly() { return prefs.getBoolean("wifi_only", false); }

    public void saveTheme(int themeMode) { prefs.edit().putInt("theme_mode", themeMode).apply(); }
    public int getTheme() { return prefs.getInt("theme_mode", AppCompatDelegate.MODE_NIGHT_NO); }

    public void resetAll() {
        prefs.edit().clear().apply();
    }

    //Método de ayuda para saber si podemos descargar la imagen
    public boolean shouldLoadImages() {
        if (!isWifiOnly()) return true;
        ConnectivityManager cm = (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm != null) {
            NetworkInfo activeNetwork = cm.getActiveNetworkInfo();
            return activeNetwork != null && activeNetwork.getType() == ConnectivityManager.TYPE_WIFI;
        }
        return false;
    }
}