/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : SplashActivity.java
 * Description : Écran de démarrage (logo, chargement des données locales)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.ui;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.emsi.memoflash.R;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.utils.UiUtils;

public class SplashActivity extends AppCompatActivity {

    private static final long DUREE_SPLASH = 1600;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Runnable suite = this::ouvrirEcranSuivant;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        UiUtils.appliquerTheme(DataRepository.getParametres().theme);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);
        TextView version = findViewById(R.id.tvVersion);
        version.setText(getString(R.string.version_app, "1.0"));
    }

    @Override
    protected void onResume() {
        super.onResume();
        handler.postDelayed(suite, DUREE_SPLASH);
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(suite);
    }

    private void ouvrirEcranSuivant() {
        // Le profil n'est demandé qu'au premier lancement
        Intent intent = DataRepository.getJoueur() == null
                ? new Intent(this, ProfileActivity.class)
                : new Intent(this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
