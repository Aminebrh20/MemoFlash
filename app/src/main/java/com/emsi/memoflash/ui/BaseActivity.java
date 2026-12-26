/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : BaseActivity.java
 * Description : Activité de base : configuration commune de la Toolbar et du bouton retour
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.ui;

import android.os.Bundle;

import androidx.appcompat.app.ActionBar;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;

import com.emsi.memoflash.R;
import com.emsi.memoflash.data.DataRepository;

public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        if (!DataRepository.isInitialized()) {
            DataRepository.init(this);
        }
        super.onCreate(savedInstanceState);
    }

    /** Installe la Toolbar comme ActionBar, avec le titre de l'écran et éventuellement la flèche retour. */
    protected void initToolbar(CharSequence titre, boolean boutonRetour) {
        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        ActionBar actionBar = getSupportActionBar();
        if (actionBar != null) {
            actionBar.setTitle(titre);
            actionBar.setDisplayHomeAsUpEnabled(boutonRetour);
        }
    }

    @Override
    public boolean onSupportNavigateUp() {
        // Bouton retour de la Toolbar : on revient à l'écran précédent
        getOnBackPressedDispatcher().onBackPressed();
        return true;
    }
}
