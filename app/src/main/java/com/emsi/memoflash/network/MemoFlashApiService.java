/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MemoFlashApiService.java
 * Description : Service REST haut niveau utilisant Volley (santé, inscription, synchronisation, classement)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.network;

import android.content.Context;
import android.net.ConnectivityManager;
import android.net.Network;
import android.net.NetworkCapabilities;

import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.data.PreferencesManager;
import com.emsi.memoflash.model.Joueur;
import com.emsi.memoflash.model.LeaderboardEntry;
import com.emsi.memoflash.model.Partie;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public final class MemoFlashApiService {

    public static final class SyncResult {
        public final int uploaded;
        public final int deleted;
        public final boolean resetApplied;

        public SyncResult(int uploaded, int deleted, boolean resetApplied) {
            this.uploaded = uploaded;
            this.deleted = deleted;
            this.resetApplied = resetApplied;
        }
    }

    private MemoFlashApiService() { }

    public static boolean isNetworkAvailable(Context context) {
        ConnectivityManager cm = (ConnectivityManager) context.getApplicationContext()
                .getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        Network active = cm.getActiveNetwork();
        if (active == null) return false;
        NetworkCapabilities caps = cm.getNetworkCapabilities(active);
        return caps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    public static void checkHealth(Context context, ApiCallback<String> callback) {
        ApiClient.get(context, ApiEndpoints.health(), false, ApiClient.DEFAULT_TAG,
                new ApiCallback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        String status = response.optString("status", "ok");
                        String version = response.optString("version", "1.0");
                        callback.onSuccess(status + " (v" + version + ")");
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        callback.onError(message, statusCode);
                    }
                });
    }

    public static void ensureRegistered(Context context, ApiCallback<Boolean> callback) {
        Joueur joueur = DataRepository.getJoueur();
        if (joueur == null) {
            callback.onError("Aucun profil local créé", 0);
            return;
        }
        String existingToken = DataRepository.getPreferences().getAuthToken();
        if (existingToken != null && !existingToken.isEmpty()) {
            callback.onSuccess(true);
            return;
        }
        registerPlayer(context, joueur, callback);
    }

    private static void registerPlayer(Context context, Joueur joueur, ApiCallback<Boolean> callback) {
        JSONObject payload = new JSONObject();
        try {
            payload.put("clientId", joueur.getRemoteId());
            payload.put("pseudo", joueur.getPseudo());
            payload.put("avatar", joueur.getAvatar());
            payload.put("dateCreation", joueur.getDateCreation());
            payload.put("dateNaissance", joueur.getDateNaissance());
            payload.put("serieJours", joueur.getSerieJours());
            payload.put("dernierDefiJour", joueur.getDernierDefiJour());
        } catch (JSONException e) {
            callback.onError("Impossible de préparer le profil JSON", 0);
            return;
        }

        ApiClient.post(context, ApiEndpoints.players(), payload, false, ApiClient.DEFAULT_TAG,
                new ApiCallback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        String token = response.optString("token", "");
                        if (token.isEmpty()) {
                            callback.onError("Réponse serveur invalide (token manquant)", 0);
                            return;
                        }
                        DataRepository.getPreferences().setAuthToken(token);
                        callback.onSuccess(true);
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        callback.onError(message, statusCode);
                    }
                });
    }

    public static void syncNow(Context context, ApiCallback<SyncResult> callback) {
        syncInternal(context.getApplicationContext(), true, callback);
    }

    public static void syncInBackground(Context context) {
        if (!DataRepository.isInitialized()) return;
        PreferencesManager prefs = DataRepository.getPreferences();
        if (!prefs.isAutoSyncEnabled() || DataRepository.getJoueur() == null) return;
        if (!isNetworkAvailable(context)) return;

        syncInternal(context.getApplicationContext(), true, new ApiCallback<SyncResult>() {
            @Override
            public void onSuccess(SyncResult result) {
                // Synchronisation silencieuse réussie
            }

            @Override
            public void onError(String message, int statusCode) {
                // Les données restent enregistrées dans SQLite et seront envoyées au prochain sync
            }
        });
    }

    private static void syncInternal(final Context appContext, final boolean allowReauth,
                                     final ApiCallback<SyncResult> callback) {
        if (DataRepository.getJoueur() == null) {
            callback.onError("Aucun profil local à synchroniser", 0);
            return;
        }
        if (!isNetworkAvailable(appContext)) {
            callback.onError("Hors ligne : données sauvegardées en local (SQLite)", 0);
            return;
        }

        ensureRegistered(appContext, new ApiCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean ok) {
                if (DataRepository.getPreferences().isResetPending()) {
                    sendPendingReset(appContext, allowReauth, callback);
                } else {
                    sendBatchSync(appContext, allowReauth, false, callback);
                }
            }

            @Override
            public void onError(String message, int statusCode) {
                callback.onError(message, statusCode);
            }
        });
    }

    private static void sendPendingReset(final Context appContext, final boolean allowReauth,
                                         final ApiCallback<SyncResult> callback) {
        ApiClient.post(appContext, ApiEndpoints.resetProgression(), new JSONObject(),
                true, ApiClient.DEFAULT_TAG, new ApiCallback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        DataRepository.getPreferences().setResetPending(false);
                        sendBatchSync(appContext, allowReauth, true, callback);
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        if (statusCode == 401 && allowReauth) {
                            handleUnauthorizedAndRetry(appContext, callback);
                        } else {
                            callback.onError(message, statusCode);
                        }
                    }
                });
    }

    private static void sendBatchSync(final Context appContext, final boolean allowReauth,
                                      final boolean resetApplied,
                                      final ApiCallback<SyncResult> callback) {
        Joueur joueur = DataRepository.getJoueur();
        List<Partie> unsynced = DataRepository.getPartiesNonSynchronisees();
        List<String> pendingDeletes = DataRepository.getSuppressionsEnAttente();

        JSONObject body = new JSONObject();
        try {
            JSONObject playerJson = new JSONObject();
            playerJson.put("pseudo", joueur.getPseudo());
            playerJson.put("avatar", joueur.getAvatar());
            playerJson.put("dateNaissance", joueur.getDateNaissance());
            playerJson.put("serieJours", joueur.getSerieJours());
            playerJson.put("dernierDefiJour", joueur.getDernierDefiJour());
            body.put("player", playerJson);

            JSONArray gamesJson = new JSONArray();
            for (Partie p : unsynced) {
                JSONObject g = new JSONObject();
                g.put("clientUuid", p.getClientUuid());
                g.put("miniJeuId", p.getMiniJeuId());
                g.put("niveau", p.getNiveau());
                g.put("date", p.getDate());
                g.put("reussites", p.getReussites());
                g.put("erreurs", p.getErreurs());
                g.put("duree", p.getDuree());
                g.put("secondesRestantes", p.getSecondesRestantes());
                g.put("terminee", p.isTerminee());
                g.put("defi", p.isDefi());
                gamesJson.put(g);
            }
            body.put("parties", gamesJson);

            JSONArray deletesJson = new JSONArray();
            for (String uuid : pendingDeletes) {
                deletesJson.put(uuid);
            }
            body.put("deletedUuids", deletesJson);
        } catch (JSONException e) {
            callback.onError("Erreur de sérialisation JSON", 0);
            return;
        }

        ApiClient.post(appContext, ApiEndpoints.gamesSync(), body, true, ApiClient.DEFAULT_TAG,
                new ApiCallback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        List<String> syncedUuids = lireTableauChaines(response.optJSONArray("syncedUuids"));
                        List<String> deletedUuids = lireTableauChaines(response.optJSONArray("deletedUuids"));
                        DataRepository.marquerPartiesSynchronisees(syncedUuids);
                        DataRepository.retirerSuppressionsEnAttente(deletedUuids);
                        DataRepository.getPreferences().setLastSyncAt(System.currentTimeMillis());
                        callback.onSuccess(new SyncResult(syncedUuids.size(), deletedUuids.size(), resetApplied));
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        if (statusCode == 401 && allowReauth) {
                            handleUnauthorizedAndRetry(appContext, callback);
                        } else {
                            callback.onError(message, statusCode);
                        }
                    }
                });
    }

    private static void handleUnauthorizedAndRetry(final Context appContext,
                                                   final ApiCallback<SyncResult> callback) {
        DataRepository.getPreferences().setAuthToken(null);
        Joueur joueur = DataRepository.getJoueur();
        if (joueur == null) {
            callback.onError("Aucun profil local", 0);
            return;
        }
        registerPlayer(appContext, joueur, new ApiCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean ok) {
                syncInternal(appContext, false, callback);
            }

            @Override
            public void onError(String message, int statusCode) {
                callback.onError(message, statusCode);
            }
        });
    }

    public static void fetchLeaderboard(Context context, int miniJeuId, int limit,
                                        Object tag, ApiCallback<List<LeaderboardEntry>> callback) {
        if (!isNetworkAvailable(context)) {
            callback.onError("Hors ligne : impossible de charger le classement", 0);
            return;
        }
        ApiClient.get(context, ApiEndpoints.leaderboard(miniJeuId, limit), false, tag,
                new ApiCallback<JSONObject>() {
                    @Override
                    public void onSuccess(JSONObject response) {
                        List<LeaderboardEntry> entries = new ArrayList<>();
                        JSONArray arr = response.optJSONArray("entries");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject item = arr.optJSONObject(i);
                                if (item == null) continue;
                                entries.add(new LeaderboardEntry(
                                        item.optInt("rang", i + 1),
                                        item.optString("clientId", ""),
                                        item.optString("pseudo", "Joueur"),
                                        item.optString("avatar", "🦊"),
                                        item.optInt("scoreTotal", 0),
                                        item.optInt("totalEtoiles", 0),
                                        item.optInt("meilleurScore", 0),
                                        item.optInt("nbParties", 0),
                                        item.optInt("serieJours", 0)
                                ));
                            }
                        }
                        callback.onSuccess(entries);
                    }

                    @Override
                    public void onError(String message, int statusCode) {
                        callback.onError(message, statusCode);
                    }
                });
    }

    private static List<String> lireTableauChaines(JSONArray arr) {
        List<String> list = new ArrayList<>();
        if (arr == null) return list;
        for (int i = 0; i < arr.length(); i++) {
            String value = arr.optString(i, "");
            if (!value.isEmpty()) list.add(value);
        }
        return list;
    }
}
