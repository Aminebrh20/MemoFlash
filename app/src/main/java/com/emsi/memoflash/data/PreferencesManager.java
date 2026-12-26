/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : PreferencesManager.java
 * Description : Persistance SharedPreferences des paramètres utilisateur et de la configuration serveur
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.emsi.memoflash.model.Parametres;

public final class PreferencesManager {

    private static final String PREFS_NAME = "memoflash_prefs";

    /** URL par défaut pointant vers le backend local depuis l'émulateur Android. */
    public static final String DEFAULT_SERVER_URL = "http://10.0.2.2:3000";

    private static final String KEY_SON = "son";
    private static final String KEY_VIBRATION = "vibration";
    private static final String KEY_LANGUE = "langue";
    private static final String KEY_THEME = "theme";
    private static final String KEY_DALTONIEN = "mode_daltonien";
    private static final String KEY_RAPPEL_ACTIF = "rappel_actif";
    private static final String KEY_RAPPEL_HEURE = "rappel_heure";
    private static final String KEY_RAPPEL_MINUTE = "rappel_minute";

    private static final String KEY_SERVER_URL = "server_url";
    private static final String KEY_AUTH_TOKEN = "auth_token";
    private static final String KEY_LAST_SYNC = "last_sync_at";
    private static final String KEY_AUTO_SYNC = "auto_sync";
    private static final String KEY_RESET_PENDING = "reset_pending";

    private final SharedPreferences prefs;

    public PreferencesManager(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public Parametres chargerParametres() {
        Parametres p = new Parametres();
        p.son = prefs.getBoolean(KEY_SON, true);
        p.vibration = prefs.getBoolean(KEY_VIBRATION, true);
        p.langue = prefs.getInt(KEY_LANGUE, 0);
        p.theme = prefs.getInt(KEY_THEME, Parametres.THEME_CLAIR);
        p.modeDaltonien = prefs.getBoolean(KEY_DALTONIEN, true);
        p.rappelActif = prefs.getBoolean(KEY_RAPPEL_ACTIF, false);
        p.rappelHeure = prefs.getInt(KEY_RAPPEL_HEURE, 19);
        p.rappelMinute = prefs.getInt(KEY_RAPPEL_MINUTE, 0);
        return p;
    }

    public void sauvegarderParametres(Parametres p) {
        prefs.edit()
                .putBoolean(KEY_SON, p.son)
                .putBoolean(KEY_VIBRATION, p.vibration)
                .putInt(KEY_LANGUE, p.langue)
                .putInt(KEY_THEME, p.theme)
                .putBoolean(KEY_DALTONIEN, p.modeDaltonien)
                .putBoolean(KEY_RAPPEL_ACTIF, p.rappelActif)
                .putInt(KEY_RAPPEL_HEURE, p.rappelHeure)
                .putInt(KEY_RAPPEL_MINUTE, p.rappelMinute)
                .apply();
    }

    public String getServerUrl() {
        String raw = prefs.getString(KEY_SERVER_URL, DEFAULT_SERVER_URL);
        return normalizeBaseUrl(raw);
    }

    public void setServerUrl(String url) {
        String normalized = normalizeBaseUrl(url);
        String previous = getServerUrl();
        SharedPreferences.Editor editor = prefs.edit().putString(KEY_SERVER_URL, normalized);
        // Si l'utilisateur change de serveur, le token précédent n'est plus valide
        if (!normalized.equals(previous)) {
            editor.remove(KEY_AUTH_TOKEN).putLong(KEY_LAST_SYNC, 0L);
        }
        editor.apply();
    }

    public String getAuthToken() {
        return prefs.getString(KEY_AUTH_TOKEN, null);
    }

    public void setAuthToken(String token) {
        if (token == null || token.trim().isEmpty()) {
            prefs.edit().remove(KEY_AUTH_TOKEN).apply();
        } else {
            prefs.edit().putString(KEY_AUTH_TOKEN, token.trim()).apply();
        }
    }

    public long getLastSyncAt() {
        return prefs.getLong(KEY_LAST_SYNC, 0L);
    }

    public void setLastSyncAt(long timestamp) {
        prefs.edit().putLong(KEY_LAST_SYNC, timestamp).apply();
    }

    public boolean isAutoSyncEnabled() {
        return prefs.getBoolean(KEY_AUTO_SYNC, true);
    }

    public void setAutoSyncEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_AUTO_SYNC, enabled).apply();
    }

    public boolean isResetPending() {
        return prefs.getBoolean(KEY_RESET_PENDING, false);
    }

    public void setResetPending(boolean pending) {
        prefs.edit().putBoolean(KEY_RESET_PENDING, pending).apply();
    }

    public static String normalizeBaseUrl(String raw) {
        if (raw == null) return DEFAULT_SERVER_URL;
        String url = raw.trim();
        if (url.isEmpty()) return DEFAULT_SERVER_URL;
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://" + url;
        }
        return url;
    }
}
