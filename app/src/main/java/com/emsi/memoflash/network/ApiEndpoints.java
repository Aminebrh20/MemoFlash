/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : ApiEndpoints.java
 * Description : Centralisation des URL de l'API REST MémoFlash
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.network;

import com.emsi.memoflash.data.DataRepository;

public final class ApiEndpoints {

    private ApiEndpoints() { }

    public static String baseUrl() {
        return DataRepository.getPreferences().getServerUrl();
    }

    public static String health() {
        return baseUrl() + "/api/health";
    }

    public static String players() {
        return baseUrl() + "/api/players";
    }

    public static String playerMe() {
        return baseUrl() + "/api/players/me";
    }

    public static String games() {
        return baseUrl() + "/api/games";
    }

    public static String gamesSync() {
        return baseUrl() + "/api/games/sync";
    }

    public static String gameByUuid(String clientUuid) {
        return baseUrl() + "/api/games/" + clientUuid;
    }

    public static String resetProgression() {
        return baseUrl() + "/api/progression/reset";
    }

    public static String leaderboard(int miniJeuId, int limit) {
        return baseUrl() + "/api/leaderboard?miniJeuId=" + miniJeuId + "&limit=" + limit;
    }
}
