/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MemoFlashApp.java
 * Description : Classe Application : initialise SQLite, SharedPreferences et Volley au démarrage
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash;

import android.app.Application;

import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.network.ApiClient;
import com.emsi.memoflash.utils.UiUtils;

public class MemoFlashApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        DataRepository.init(this);
        ApiClient.init(this);
        UiUtils.appliquerTheme(DataRepository.getParametres().theme);
    }
}
