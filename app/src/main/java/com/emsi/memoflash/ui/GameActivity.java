/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : GameActivity.java
 * Description : Écran de partie : plateau, chronomètre, score, erreurs, pause ; gestion du cycle de vie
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
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;

import com.emsi.memoflash.R;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.game.MoteurJeu;
import com.emsi.memoflash.model.MiniJeu;
import com.emsi.memoflash.model.Niveau;
import com.emsi.memoflash.utils.Constants;
import com.emsi.memoflash.utils.UiUtils;

/**
 * Activité choisie pour la manipulation du cycle de vie (Partie 3.6 du TP).
 * Les méthodes onStart, onResume, onPause, onStop et onDestroy sont redéfinies :
 * la partie se met en pause automatiquement quand l'écran n'est plus visible, et son état
 * (temps, score, erreurs, plateau) est conservé lors d'un changement d'orientation.
 */
public class GameActivity extends BaseActivity implements MoteurJeu.Ecouteur {

    private static final String TAG = "CycleVie_GameActivity";

    private static final int ETAT_DECOMPTE = 0;
    private static final int ETAT_JEU = 1;
    private static final int ETAT_PAUSE = 2;
    private static final int ETAT_FIN = 3;

    private final Handler handler = new Handler(Looper.getMainLooper());

    private MiniJeu miniJeu;
    private Niveau niveau;
    private boolean defi;
    private MoteurJeu moteur;

    private TextView tvChrono, tvReussites, tvErreurs, tvConsigne, tvOverlay, tvCycleVie;

    private int etat = ETAT_DECOMPTE;
    private int decompte = 3;
    private int tempsRestant;
    private int reussites;
    private int erreurs;
    private boolean pauseAutomatique;
    private AlertDialog dialogueCourant;
    private final StringBuilder journal = new StringBuilder();

    /** Chronomètre : décompte d'une seconde tant que la partie est en cours. */
    private final Runnable chrono = new Runnable() {
        @Override
        public void run() {
            if (etat == ETAT_JEU) {
                tempsRestant--;
                majInfos();
                if (tempsRestant <= 0) {
                    tempsEcoule();
                    return;
                }
            }
            handler.postDelayed(this, 1000);
        }
    };

    /** Compte à rebours de 3 secondes avant le début de la partie. */
    private final Runnable rebours = new Runnable() {
        @Override
        public void run() {
            decompte--;
            if (decompte > 0) {
                tvOverlay.setText(String.valueOf(decompte));
                handler.postDelayed(this, 1000);
            } else {
                tvOverlay.setVisibility(View.GONE);
                etat = ETAT_JEU;
                moteur.demarrer(null);
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_game);

        // Données reçues de l'écran précédent
        Intent intent = getIntent();
        miniJeu = DataRepository.getMiniJeu(intent.getIntExtra(Constants.EXTRA_MINI_JEU, MiniJeu.PAIRES));
        niveau = Niveau.pour(miniJeu.getId(), intent.getIntExtra(Constants.EXTRA_NIVEAU, 1));
        defi = intent.getBooleanExtra(Constants.EXTRA_DEFI, false);
        initToolbar(getString(R.string.titre_partie, miniJeu.getNom(), niveau.getNumero()), true);

        tvChrono = findViewById(R.id.tvChrono);
        tvReussites = findViewById(R.id.tvReussites);
        tvErreurs = findViewById(R.id.tvErreurs);
        tvConsigne = findViewById(R.id.tvConsigne);
        tvOverlay = findViewById(R.id.tvOverlay);
        tvCycleVie = findViewById(R.id.tvCycleVie);
        FrameLayout plateau = findViewById(R.id.plateau);
        findViewById(R.id.btnPause).setOnClickListener(v -> mettreEnPause(true));
        findViewById(R.id.tvDefiBandeau).setVisibility(defi ? View.VISIBLE : View.GONE);

        moteur = MoteurJeu.creer(this, plateau, niveau, this);

        if (savedInstanceState != null && savedInstanceState.getInt("etat", ETAT_DECOMPTE) != ETAT_DECOMPTE) {
            // Restauration après un changement d'orientation : la partie reprend en pause
            tempsRestant = savedInstanceState.getInt("tempsRestant");
            reussites = savedInstanceState.getInt("reussites");
            erreurs = savedInstanceState.getInt("erreurs");
            journal.append(savedInstanceState.getString("journal", ""));
            moteur.demarrer(savedInstanceState.getBundle("moteur"));
            moteur.pause();
            etat = ETAT_PAUSE;
            afficherOverlayPause();
            pauseAutomatique = true;
            Toast.makeText(this, R.string.etat_restaure, Toast.LENGTH_SHORT).show();
        } else {
            tempsRestant = niveau.getTempsLimite();
            tvOverlay.setText(String.valueOf(decompte));
            tvOverlay.setVisibility(View.VISIBLE);
            tvConsigne.setText(R.string.consigne_preparez_vous);
        }
        majInfos();

        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (etat == ETAT_FIN) finish();
                else if (etat == ETAT_DECOMPTE) finish();
                else mettreEnPause(true);
            }
        });
        tracer("onCreate");
    }

    // ---------------------------------------------------------------- Cycle de vie

    @Override
    protected void onStart() {
        super.onStart();
        tracer("onStart");
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        tracer("onRestart");
    }

    @Override
    protected void onResume() {
        super.onResume();
        tracer("onResume");
        handler.postDelayed(chrono, 1000);
        if (etat == ETAT_DECOMPTE) handler.postDelayed(rebours, 1000);
        if (etat == ETAT_PAUSE && pauseAutomatique) {
            pauseAutomatique = false;
            afficherDialoguePause();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        tracer("onPause");
        handler.removeCallbacks(chrono);
        handler.removeCallbacks(rebours);
        if (etat == ETAT_JEU) {
            // Le joueur quitte l'écran (appel, rotation, bouton accueil…) : pause automatique
            mettreEnPause(false);
            pauseAutomatique = true;
        }
    }

    @Override
    protected void onStop() {
        super.onStop();
        tracer("onStop");
    }

    @Override
    protected void onDestroy() {
        tracer("onDestroy");
        if (dialogueCourant != null && dialogueCourant.isShowing()) dialogueCourant.dismiss();
        if (moteur != null) moteur.liberer();
        handler.removeCallbacksAndMessages(null);
        super.onDestroy();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        tracer("onSaveInstanceState");
        outState.putInt("etat", etat == ETAT_FIN ? ETAT_PAUSE : etat);
        outState.putInt("tempsRestant", tempsRestant);
        outState.putInt("reussites", reussites);
        outState.putInt("erreurs", erreurs);
        outState.putString("journal", journal.toString());
        Bundle etatMoteur = new Bundle();
        moteur.sauvegarder(etatMoteur);
        outState.putBundle("moteur", etatMoteur);
    }

    /** Trace chaque méthode du cycle de vie dans Logcat et à l'écran. */
    private void tracer(String methode) {
        Log.d(TAG, methode + " (état = " + etat + ", temps restant = " + tempsRestant + " s)");
        if (journal.length() > 0) journal.append(" → ");
        journal.append(methode);
        if (journal.length() > 160) journal.delete(0, journal.length() - 160);
        if (tvCycleVie != null) tvCycleVie.setText(getString(R.string.cycle_de_vie, journal));
    }

    // ---------------------------------------------------------------- Pause / reprise

    private void mettreEnPause(boolean afficherDialogue) {
        if (etat != ETAT_JEU) {
            if (etat == ETAT_PAUSE && afficherDialogue) afficherDialoguePause();
            return;
        }
        etat = ETAT_PAUSE;
        moteur.pause();
        afficherOverlayPause();
        if (afficherDialogue) afficherDialoguePause();
    }

    /** Le plateau est masqué pendant la pause pour empêcher de mémoriser. */
    private void afficherOverlayPause() {
        tvOverlay.setText(R.string.pause_overlay);
        tvOverlay.setVisibility(View.VISIBLE);
        tvConsigne.setText(R.string.consigne_pause);
    }

    private void afficherDialoguePause() {
        if (dialogueCourant != null && dialogueCourant.isShowing()) return;
        dialogueCourant = new AlertDialog.Builder(this)
                .setTitle(R.string.pause)
                .setMessage(getString(R.string.pause_message, UiUtils.duree(tempsRestant), reussites, erreurs))
                .setCancelable(false)
                .setPositiveButton(R.string.reprendre, (d, w) -> reprendre())
                .setNeutralButton(R.string.recommencer, (d, w) -> recommencer())
                .setNegativeButton(R.string.abandonner, (d, w) -> confirmerAbandon())
                .show();
    }

    private void reprendre() {
        etat = ETAT_JEU;
        tvOverlay.setVisibility(View.GONE);
        moteur.reprendre();
    }

    private void recommencer() {
        moteur.liberer();
        etat = ETAT_FIN;
        Intent intent = new Intent(getIntent());
        finish();
        startActivity(intent);
    }

    private void confirmerAbandon() {
        dialogueCourant = new AlertDialog.Builder(this)
                .setTitle(R.string.abandonner_titre)
                .setMessage(R.string.abandonner_message)
                .setCancelable(false)
                .setPositiveButton(R.string.abandonner, (d, w) -> abandonner())
                .setNegativeButton(R.string.annuler, (d, w) -> afficherDialoguePause())
                .show();
    }

    private void abandonner() {
        etat = ETAT_FIN;
        moteur.liberer();
        DataRepository.enregistrerPartie(miniJeu.getId(), niveau.getNumero(), reussites, erreurs,
                niveau.getTempsLimite() - tempsRestant, 0, false, defi);
        Toast.makeText(this, R.string.partie_abandonnee, Toast.LENGTH_SHORT).show();
        finish();
    }

    // ---------------------------------------------------------------- Écouteur du moteur

    @Override
    public void onReussite() {
        reussites++;
        majInfos();
    }

    @Override
    public boolean onErreur() {
        erreurs++;
        majInfos();
        if (miniJeu.limiteErreurs() && erreurs >= 3) {
            terminer(false);
            return false;
        }
        return true;
    }

    @Override
    public void onGagne() {
        terminer(true);
    }

    @Override
    public void onConsigne(String consigne) {
        tvConsigne.setText(consigne);
    }

    private void tempsEcoule() {
        // Couleur piège se joue « contre la montre » : la fin du temps termine la partie normalement
        terminer(miniJeu.getId() == MiniJeu.COULEUR_PIEGE);
    }

    private void terminer(boolean reussie) {
        if (etat == ETAT_FIN) return;
        etat = ETAT_FIN;
        moteur.liberer();
        handler.removeCallbacksAndMessages(null);

        Intent intent = new Intent(this, ResultActivity.class);
        intent.putExtra(Constants.EXTRA_MINI_JEU, miniJeu.getId());
        intent.putExtra(Constants.EXTRA_NIVEAU, niveau.getNumero());
        intent.putExtra(Constants.EXTRA_REUSSITES, reussites);
        intent.putExtra(Constants.EXTRA_ERREURS, erreurs);
        intent.putExtra(Constants.EXTRA_DUREE, niveau.getTempsLimite() - Math.max(0, tempsRestant));
        intent.putExtra(Constants.EXTRA_RESTANT, Math.max(0, tempsRestant));
        intent.putExtra(Constants.EXTRA_TERMINEE, reussie);
        intent.putExtra(Constants.EXTRA_DEFI, defi);
        startActivity(intent);
        finish();
    }

    private void majInfos() {
        tvChrono.setText(getString(R.string.info_chrono, UiUtils.duree(Math.max(0, tempsRestant))));
        tvReussites.setText(getString(R.string.info_reussites, reussites));
        tvErreurs.setText(miniJeu.limiteErreurs()
                ? getString(R.string.info_erreurs_max, erreurs, 3)
                : getString(R.string.info_erreurs, erreurs));
        tvChrono.setTextColor(getColor(tempsRestant <= 10 ? R.color.erreur : R.color.texte_principal));
    }

    // ---------------------------------------------------------------- Menu d'options

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.menu_partie, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_pause) {
            mettreEnPause(true);
            return true;
        } else if (id == R.id.action_regles_partie) {
            boolean enJeu = etat == ETAT_JEU;
            if (enJeu) {
                etat = ETAT_PAUSE;
                moteur.pause();
                afficherOverlayPause();
            }
            dialogueCourant = new AlertDialog.Builder(this)
                    .setTitle(R.string.regles_du_jeu)
                    .setMessage(miniJeu.getRegles())
                    .setCancelable(false)
                    .setPositiveButton(R.string.reprendre, (d, w) -> {
                        if (enJeu) reprendre();
                    })
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
