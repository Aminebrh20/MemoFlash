/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : ApiClient.java
 * Description : Singleton Volley gérant la RequestQueue et les requêtes HTTP JSON
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.network;

import android.content.Context;

import com.android.volley.DefaultRetryPolicy;
import com.android.volley.NoConnectionError;
import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.TimeoutError;
import com.android.volley.VolleyError;
import com.android.volley.toolbox.JsonObjectRequest;
import com.android.volley.toolbox.Volley;
import com.emsi.memoflash.data.DataRepository;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class ApiClient {

    public static final String DEFAULT_TAG = "memoflash_api";
    private static final int TIMEOUT_MS = 8000;
    private static final int MAX_RETRIES = 1;

    private static RequestQueue requestQueue;

    private ApiClient() { }

    public static synchronized void init(Context context) {
        if (requestQueue == null) {
            requestQueue = Volley.newRequestQueue(context.getApplicationContext());
        }
    }

    public static synchronized RequestQueue getRequestQueue(Context context) {
        if (requestQueue == null) {
            init(context);
        }
        return requestQueue;
    }

    public static void cancelAll(Object tag) {
        if (requestQueue != null) {
            requestQueue.cancelAll(tag);
        }
    }

    public static void get(Context context, String url, boolean includeAuth,
                           Object tag, ApiCallback<JSONObject> callback) {
        enqueue(context, Request.Method.GET, url, null, includeAuth, tag, callback);
    }

    public static void post(Context context, String url, JSONObject body, boolean includeAuth,
                            Object tag, ApiCallback<JSONObject> callback) {
        enqueue(context, Request.Method.POST, url, body, includeAuth, tag, callback);
    }

    public static void put(Context context, String url, JSONObject body, boolean includeAuth,
                           Object tag, ApiCallback<JSONObject> callback) {
        enqueue(context, Request.Method.PUT, url, body, includeAuth, tag, callback);
    }

    public static void delete(Context context, String url, boolean includeAuth,
                              Object tag, ApiCallback<JSONObject> callback) {
        enqueue(context, Request.Method.DELETE, url, null, includeAuth, tag, callback);
    }

    private static void enqueue(Context context, int method, String url, JSONObject body,
                                final boolean includeAuth, Object tag,
                                final ApiCallback<JSONObject> callback) {
        JsonObjectRequest request = new JsonObjectRequest(
                method,
                url,
                body,
                response -> {
                    if (callback != null) callback.onSuccess(response);
                },
                error -> {
                    if (callback != null) {
                        int status = error.networkResponse != null
                                ? error.networkResponse.statusCode : 0;
                        callback.onError(formatError(error, status), status);
                    }
                }
        ) {
            @Override
            public Map<String, String> getHeaders() {
                Map<String, String> headers = new HashMap<>();
                headers.put("Accept", "application/json");
                headers.put("Content-Type", "application/json; charset=utf-8");
                if (includeAuth && DataRepository.isInitialized()) {
                    String token = DataRepository.getPreferences().getAuthToken();
                    if (token != null && !token.isEmpty()) {
                        headers.put("Authorization", "Bearer " + token);
                    }
                }
                return headers;
            }
        };

        request.setRetryPolicy(new DefaultRetryPolicy(TIMEOUT_MS, MAX_RETRIES, 1.0f));
        request.setShouldCache(false);
        request.setTag(tag != null ? tag : DEFAULT_TAG);
        getRequestQueue(context).add(request);
    }

    private static String formatError(VolleyError error, int status) {
        if (error instanceof NoConnectionError) {
            return "Serveur inaccessible (mode hors ligne)";
        }
        if (error instanceof TimeoutError) {
            return "Délai de connexion dépassé";
        }
        if (error.networkResponse != null && error.networkResponse.data != null) {
            try {
                String raw = new String(error.networkResponse.data, StandardCharsets.UTF_8);
                JSONObject json = new JSONObject(raw);
                String serverMessage = json.optString("error", "");
                if (!serverMessage.isEmpty()) {
                    return serverMessage;
                }
            } catch (Exception ignored) {
                // Réponse non JSON : on renvoie un message générique ci-dessous
            }
        }
        if (status == 401) return "Session expirée ou non autorisée";
        if (status == 404) return "Ressource introuvable sur le serveur";
        if (status >= 500) return "Erreur interne du serveur (" + status + ")";
        return status > 0 ? "Erreur HTTP " + status : "Erreur réseau Volley";
    }
}
