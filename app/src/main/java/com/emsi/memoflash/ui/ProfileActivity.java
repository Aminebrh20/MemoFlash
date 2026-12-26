/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : ProfileActivity.java
 * Description : Création du profil local : pseudo, avatar, date de naissance
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.ui;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TableLayout;
import android.widget.TableRow;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.emsi.memoflash.R;
import com.emsi.memoflash.data.DataRepository;
import com.emsi.memoflash.network.MemoFlashApiService;
import com.emsi.memoflash.utils.Constants;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

public class ProfileActivity extends BaseActivity {

    private static final int AGE_MINIMUM = 12;

    private EditText etPseudo;
    private TextView tvAvatarApercu;
    private TextView tvDateNaissance;
    private CheckBox cbConfidentialite;
    private Button btnCommencer;
    private final List<TextView> vuesAvatars = new ArrayList<>();
    private int avatarChoisi = 0;
    private long dateNaissance = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_profile);
        initToolbar(getString(R.string.titre_profil), false);

        etPseudo = findViewById(R.id.etPseudo);
        tvAvatarApercu = findViewById(R.id.tvAvatarApercu);
        tvDateNaissance = findViewById(R.id.tvDateNaissance);
        cbConfidentialite = findViewById(R.id.cbConfidentialite);
        btnCommencer = findViewById(R.id.btnCommencer);

        if (savedInstanceState != null) {
            avatarChoisi = savedInstanceState.getInt("avatar", 0);
            dateNaissance = savedInstanceState.getLong("naissance", 0);
        }

        initAvatars();
        afficherDateNaissance();

        findViewById(R.id.btnDateNaissance).setOnClickListener(v -> choisirDateNaissance());
        cbConfidentialite.setOnCheckedChangeListener((bouton, coche) -> btnCommencer.setEnabled(coche));
        btnCommencer.setEnabled(cbConfidentialite.isChecked());
        btnCommencer.setOnClickListener(v -> validerProfil());
    }

    /** Remplit la TableLayout des 8 avatars et gère la sélection. */
    private void initAvatars() {
        TableLayout table = findViewById(R.id.tableAvatars);
        int index = 0;
        for (int r = 0; r < table.getChildCount(); r++) {
            TableRow ligne = (TableRow) table.getChildAt(r);
            for (int c = 0; c < ligne.getChildCount(); c++) {
                final int position = index++;
                TextView avatar = (TextView) ligne.getChildAt(c);
                avatar.setText(Constants.AVATARS[position]);
                avatar.setOnClickListener(v -> selectionnerAvatar(position));
                vuesAvatars.add(avatar);
            }
        }
        selectionnerAvatar(avatarChoisi);
    }

    private void selectionnerAvatar(int position) {
        avatarChoisi = position;
        for (int i = 0; i < vuesAvatars.size(); i++) {
            vuesAvatars.get(i).setBackgroundResource(
                    i == position ? R.drawable.bg_avatar_selectionne : R.drawable.bg_avatar);
        }
        tvAvatarApercu.setText(Constants.AVATARS[position]);
    }

    private void choisirDateNaissance() {
        Calendar cal = Calendar.getInstance();
        if (dateNaissance > 0) cal.setTimeInMillis(dateNaissance);
        else cal.add(Calendar.YEAR, -18);
        DatePickerDialog dialog = new DatePickerDialog(this, (picker, annee, mois, jour) -> {
            Calendar choisi = Calendar.getInstance();
            choisi.set(annee, mois, jour, 0, 0, 0);
            dateNaissance = choisi.getTimeInMillis();
            afficherDateNaissance();
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH));
        dialog.getDatePicker().setMaxDate(System.currentTimeMillis());
        dialog.show();
    }

    private void afficherDateNaissance() {
        if (dateNaissance == 0) {
            tvDateNaissance.setText(R.string.date_non_renseignee);
        } else {
            String date = new SimpleDateFormat("dd/MM/yyyy", Locale.FRANCE).format(dateNaissance);
            tvDateNaissance.setText(getString(R.string.date_naissance_valeur, date, calculerAge()));
        }
    }

    private int calculerAge() {
        Calendar naissance = Calendar.getInstance();
        naissance.setTimeInMillis(dateNaissance);
        Calendar maintenant = Calendar.getInstance();
        int age = maintenant.get(Calendar.YEAR) - naissance.get(Calendar.YEAR);
        if (maintenant.get(Calendar.DAY_OF_YEAR) < naissance.get(Calendar.DAY_OF_YEAR)) age--;
        return age;
    }

    private void validerProfil() {
        String pseudo = etPseudo.getText().toString().trim();
        if (TextUtils.isEmpty(pseudo) || pseudo.length() < 2) {
            etPseudo.setError(getString(R.string.erreur_pseudo));
            etPseudo.requestFocus();
            return;
        }
        if (dateNaissance > 0 && calculerAge() < AGE_MINIMUM) {
            // AlertDialog : information importante sur le public visé
            new AlertDialog.Builder(this)
                    .setTitle(R.string.titre_public_vise)
                    .setMessage(getString(R.string.message_public_vise, AGE_MINIMUM))
                    .setPositiveButton(R.string.continuer, (d, w) -> creerProfil(pseudo))
                    .setNegativeButton(R.string.annuler, null)
                    .show();
            return;
        }
        creerProfil(pseudo);
    }

    private void creerProfil(String pseudo) {
        DataRepository.creerJoueur(pseudo, Constants.AVATARS[avatarChoisi], dateNaissance);
        MemoFlashApiService.syncInBackground(this);
        Intent intent = new Intent(this, MainActivity.class);
        intent.putExtra(Constants.EXTRA_PSEUDO, pseudo); // donnée transmise à l'accueil
        startActivity(intent);
        finish();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt("avatar", avatarChoisi);
        outState.putLong("naissance", dateNaissance);
    }

}
