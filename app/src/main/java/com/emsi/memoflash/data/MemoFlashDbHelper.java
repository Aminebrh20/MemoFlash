/*
 * Projet : MémoFlash - Jeu mobile de mémoire et de concentration
 * Fichier : MemoFlashDbHelper.java
 * Description : Base de données SQLite locale (tables joueur, mini_jeux, progression, parties, badges, pending_deletes)
 * Responsable(s) :
 * - BOURAHLA Amine
 * - AIT ALAYA Yassine
 * - MOURAD Adam
 * - EL ABHAR Ghali
 */
package com.emsi.memoflash.data;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.emsi.memoflash.model.Badge;
import com.emsi.memoflash.model.Joueur;
import com.emsi.memoflash.model.MiniJeu;
import com.emsi.memoflash.model.Partie;

import java.util.ArrayList;
import java.util.List;

public class MemoFlashDbHelper extends SQLiteOpenHelper {

    public static final String DB_NAME = "memoflash.db";
    public static final int DB_VERSION = 1;

    public static final String TABLE_JOUEUR = "joueur";
    public static final String TABLE_MINI_JEUX = "mini_jeux";
    public static final String TABLE_PROGRESSION = "progression";
    public static final String TABLE_PARTIES = "parties";
    public static final String TABLE_BADGES = "badges";
    public static final String TABLE_PENDING_DELETES = "pending_deletes";

    private static final int VERROUILLE = -1;

    public MemoFlashDbHelper(Context context) {
        super(context.getApplicationContext(), DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE " + TABLE_JOUEUR + " ("
                + "id INTEGER PRIMARY KEY CHECK (id = 1), "
                + "remote_id TEXT NOT NULL, "
                + "pseudo TEXT NOT NULL, "
                + "avatar TEXT NOT NULL, "
                + "date_creation INTEGER NOT NULL, "
                + "date_naissance INTEGER NOT NULL DEFAULT 0, "
                + "serie_jours INTEGER NOT NULL DEFAULT 0, "
                + "dernier_defi_jour INTEGER NOT NULL DEFAULT -1"
                + ")");

        db.execSQL("CREATE TABLE " + TABLE_MINI_JEUX + " ("
                + "id INTEGER PRIMARY KEY, "
                + "nom TEXT NOT NULL, "
                + "capacite TEXT NOT NULL, "
                + "description TEXT NOT NULL, "
                + "regles TEXT NOT NULL, "
                + "icone TEXT NOT NULL"
                + ")");

        db.execSQL("CREATE TABLE " + TABLE_PROGRESSION + " ("
                + "mini_jeu_id INTEGER NOT NULL, "
                + "niveau INTEGER NOT NULL, "
                + "etoiles INTEGER NOT NULL, "
                + "meilleur_score INTEGER NOT NULL DEFAULT 0, "
                + "PRIMARY KEY (mini_jeu_id, niveau), "
                + "FOREIGN KEY (mini_jeu_id) REFERENCES " + TABLE_MINI_JEUX + "(id) ON DELETE CASCADE"
                + ")");

        db.execSQL("CREATE TABLE " + TABLE_PARTIES + " ("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "client_uuid TEXT UNIQUE NOT NULL, "
                + "mini_jeu_id INTEGER NOT NULL, "
                + "niveau INTEGER NOT NULL, "
                + "date INTEGER NOT NULL, "
                + "score INTEGER NOT NULL, "
                + "reussites INTEGER NOT NULL, "
                + "erreurs INTEGER NOT NULL, "
                + "duree INTEGER NOT NULL, "
                + "secondes_restantes INTEGER NOT NULL DEFAULT 0, "
                + "etoiles INTEGER NOT NULL, "
                + "terminee INTEGER NOT NULL, "
                + "defi INTEGER NOT NULL DEFAULT 0, "
                + "synced INTEGER NOT NULL DEFAULT 0, "
                + "FOREIGN KEY (mini_jeu_id) REFERENCES " + TABLE_MINI_JEUX + "(id) ON DELETE CASCADE"
                + ")");

        db.execSQL("CREATE INDEX idx_parties_date ON " + TABLE_PARTIES + " (date DESC)");
        db.execSQL("CREATE INDEX idx_parties_jeu_date ON " + TABLE_PARTIES + " (mini_jeu_id, date DESC)");

        db.execSQL("CREATE TABLE " + TABLE_BADGES + " ("
                + "id INTEGER PRIMARY KEY, "
                + "nom TEXT NOT NULL, "
                + "condition_texte TEXT NOT NULL, "
                + "icone TEXT NOT NULL, "
                + "date_obtention INTEGER NOT NULL DEFAULT 0"
                + ")");

        db.execSQL("CREATE TABLE " + TABLE_PENDING_DELETES + " ("
                + "client_uuid TEXT PRIMARY KEY"
                + ")");

        initialiserReferentiels(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Pour la v1, aucune migration antérieure ; conserver les futures migrations par palier.
        if (oldVersion < 1) {
            onCreate(db);
        }
    }

    private void initialiserReferentiels(SQLiteDatabase db) {
        insererMiniJeu(db, MiniJeu.PAIRES, "Paires", "Mémoire visuelle",
                "Retrouvez les paires de cartes identiques.",
                "Les cartes sont montrées quelques secondes puis retournées face cachée. "
                        + "Touchez deux cartes à la fois pour retrouver les paires identiques. "
                        + "Chaque paire trouvée est une réussite, chaque paire ratée une erreur.",
                "🃏");
        insererMiniJeu(db, MiniJeu.SEQUENCE, "Séquence lumineuse", "Mémoire de travail",
                "Reproduisez la séquence de pastilles colorées.",
                "Des pastilles colorées s'allument dans un certain ordre. Reproduisez la séquence "
                        + "en touchant les pastilles dans le même ordre. Trois manches par niveau ; "
                        + "la partie s'arrête à la troisième erreur.",
                "💡");
        insererMiniJeu(db, MiniJeu.GRILLE_FLASH, "Grille flash", "Mémoire spatiale",
                "Retrouvez les cases qui se sont allumées.",
                "Des cases s'allument pendant un court instant puis s'éteignent. Touchez toutes les "
                        + "cases dont vous vous souvenez. Trois manches par niveau ; la partie "
                        + "s'arrête à la troisième erreur.",
                "🔲");
        insererMiniJeu(db, MiniJeu.COULEUR_PIEGE, "Couleur piège", "Attention sélective",
                "Touchez la couleur de l'encre, pas le mot !",
                "Un nom de couleur s'affiche dans une autre couleur d'encre. Touchez le bouton "
                        + "correspondant à la couleur de l'ENCRE. À partir du niveau 5, la consigne "
                        + "est parfois inversée : lisez-la bien !",
                "🎨");

        insererBadge(db, 1, "Premier pas", "Terminer une première partie", "🎯");
        insererBadge(db, 2, "Perfectionniste", "Obtenir 3 étoiles sur un niveau", "⭐");
        insererBadge(db, 3, "Explorateur", "Jouer aux 4 mini-jeux", "🧭");
        insererBadge(db, 4, "Œil de lynx", "Atteindre 90 % de précision à Couleur piège", "👁");
        insererBadge(db, 5, "Série de 7", "Réussir le défi du jour 7 jours de suite", "🔥");
        insererBadge(db, 6, "Mémoire d'éléphant", "Réussir le niveau 10 de Paires", "🐘");
        insererBadge(db, 7, "Marathonien", "Jouer 50 parties", "🏃");
        insererBadge(db, 8, "Collectionneur", "Obtenir 3 étoiles sur tous les niveaux", "👑");

        reinitialiserTableProgression(db);
    }

    private void insererMiniJeu(SQLiteDatabase db, int id, String nom, String capacite,
                                String description, String regles, String icone) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("nom", nom);
        cv.put("capacite", capacite);
        cv.put("description", description);
        cv.put("regles", regles);
        cv.put("icone", icone);
        db.insertWithOnConflict(TABLE_MINI_JEUX, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    private void insererBadge(SQLiteDatabase db, int id, String nom, String condition, String icone) {
        ContentValues cv = new ContentValues();
        cv.put("id", id);
        cv.put("nom", nom);
        cv.put("condition_texte", condition);
        cv.put("icone", icone);
        cv.put("date_obtention", 0L);
        db.insertWithOnConflict(TABLE_BADGES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    private void reinitialiserTableProgression(SQLiteDatabase db) {
        for (int j = 0; j < 4; j++) {
            for (int n = 1; n <= MiniJeu.NB_NIVEAUX; n++) {
                ContentValues cv = new ContentValues();
                cv.put("mini_jeu_id", j);
                cv.put("niveau", n);
                cv.put("etoiles", n == 1 ? 0 : VERROUILLE);
                cv.put("meilleur_score", 0);
                db.insertWithOnConflict(TABLE_PROGRESSION, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
            }
        }
    }

    // ------------------------------------------------------------------ Joueur

    public Joueur getJoueur() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.query(TABLE_JOUEUR, null, "id = 1", null, null, null, null);
            if (c.moveToFirst()) {
                return new Joueur(
                        c.getString(c.getColumnIndexOrThrow("remote_id")),
                        c.getString(c.getColumnIndexOrThrow("pseudo")),
                        c.getString(c.getColumnIndexOrThrow("avatar")),
                        c.getLong(c.getColumnIndexOrThrow("date_creation")),
                        c.getLong(c.getColumnIndexOrThrow("date_naissance")),
                        c.getInt(c.getColumnIndexOrThrow("serie_jours")),
                        c.getLong(c.getColumnIndexOrThrow("dernier_defi_jour"))
                );
            }
            return null;
        } finally {
            if (c != null) c.close();
        }
    }

    public void saveJoueur(Joueur joueur) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put("id", 1);
        cv.put("remote_id", joueur.getRemoteId());
        cv.put("pseudo", joueur.getPseudo());
        cv.put("avatar", joueur.getAvatar());
        cv.put("date_creation", joueur.getDateCreation());
        cv.put("date_naissance", joueur.getDateNaissance());
        cv.put("serie_jours", joueur.getSerieJours());
        cv.put("dernier_defi_jour", joueur.getDernierDefiJour());
        db.insertWithOnConflict(TABLE_JOUEUR, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ------------------------------------------------------------------ Progression

    public void chargerProgression(int[][] etoiles, int[][] meilleursScores) {
        for (int j = 0; j < 4; j++) {
            for (int n = 0; n < MiniJeu.NB_NIVEAUX; n++) {
                etoiles[j][n] = n == 0 ? 0 : VERROUILLE;
                meilleursScores[j][n] = 0;
            }
        }
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.query(TABLE_PROGRESSION, null, null, null, null, null, null);
            while (c.moveToNext()) {
                int j = c.getInt(c.getColumnIndexOrThrow("mini_jeu_id"));
                int n = c.getInt(c.getColumnIndexOrThrow("niveau"));
                if (j >= 0 && j < 4 && n >= 1 && n <= MiniJeu.NB_NIVEAUX) {
                    etoiles[j][n - 1] = c.getInt(c.getColumnIndexOrThrow("etoiles"));
                    meilleursScores[j][n - 1] = c.getInt(c.getColumnIndexOrThrow("meilleur_score"));
                }
            }
        } finally {
            if (c != null) c.close();
        }
    }

    public void upsertProgression(SQLiteDatabase db, int jeu, int niveau, int etoiles, int meilleurScore) {
        ContentValues cv = new ContentValues();
        cv.put("mini_jeu_id", jeu);
        cv.put("niveau", niveau);
        cv.put("etoiles", etoiles);
        cv.put("meilleur_score", meilleurScore);
        db.insertWithOnConflict(TABLE_PROGRESSION, null, cv, SQLiteDatabase.CONFLICT_REPLACE);
    }

    // ------------------------------------------------------------------ Badges

    public List<Badge> getBadges() {
        List<Badge> liste = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.query(TABLE_BADGES, null, null, null, null, null, "id ASC");
            while (c.moveToNext()) {
                liste.add(new Badge(
                        c.getInt(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("nom")),
                        c.getString(c.getColumnIndexOrThrow("condition_texte")),
                        c.getString(c.getColumnIndexOrThrow("icone")),
                        c.getLong(c.getColumnIndexOrThrow("date_obtention"))
                ));
            }
        } finally {
            if (c != null) c.close();
        }
        return liste;
    }

    public void updateBadgeDate(SQLiteDatabase db, int badgeId, long dateObtention) {
        ContentValues cv = new ContentValues();
        cv.put("date_obtention", dateObtention);
        db.update(TABLE_BADGES, cv, "id = ?", new String[]{String.valueOf(badgeId)});
    }

    // ------------------------------------------------------------------ Parties

    public long insertPartie(SQLiteDatabase db, Partie p) {
        ContentValues cv = new ContentValues();
        cv.put("client_uuid", p.getClientUuid());
        cv.put("mini_jeu_id", p.getMiniJeuId());
        cv.put("niveau", p.getNiveau());
        cv.put("date", p.getDate());
        cv.put("score", p.getScore());
        cv.put("reussites", p.getReussites());
        cv.put("erreurs", p.getErreurs());
        cv.put("duree", p.getDuree());
        cv.put("secondes_restantes", p.getSecondesRestantes());
        cv.put("etoiles", p.getEtoiles());
        cv.put("terminee", p.isTerminee() ? 1 : 0);
        cv.put("defi", p.isDefi() ? 1 : 0);
        cv.put("synced", p.isSynced() ? 1 : 0);
        return db.insertWithOnConflict(TABLE_PARTIES, null, cv, SQLiteDatabase.CONFLICT_IGNORE);
    }

    public List<Partie> getParties(int jeu, long dateLimite) {
        List<Partie> resultat = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        String selection;
        String[] args;
        if (jeu < 0) {
            selection = "date >= ?";
            args = new String[]{String.valueOf(dateLimite)};
        } else {
            selection = "mini_jeu_id = ? AND date >= ?";
            args = new String[]{String.valueOf(jeu), String.valueOf(dateLimite)};
        }
        Cursor c = null;
        try {
            c = db.query(TABLE_PARTIES, null, selection, args, null, null, "date DESC, id DESC");
            while (c.moveToNext()) {
                resultat.add(lirePartie(c));
            }
        } finally {
            if (c != null) c.close();
        }
        return resultat;
    }

    public List<Partie> getAllParties() {
        List<Partie> resultat = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.query(TABLE_PARTIES, null, null, null, null, null, "date ASC, id ASC");
            while (c.moveToNext()) {
                resultat.add(lirePartie(c));
            }
        } finally {
            if (c != null) c.close();
        }
        return resultat;
    }

    public List<Partie> getUnsyncedParties() {
        List<Partie> resultat = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.query(TABLE_PARTIES, null, "synced = 0", null, null, null, "date ASC, id ASC");
            while (c.moveToNext()) {
                resultat.add(lirePartie(c));
            }
        } finally {
            if (c != null) c.close();
        }
        return resultat;
    }

    public int countUnsyncedParties() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_PARTIES + " WHERE synced = 0", null);
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            if (c != null) c.close();
        }
    }

    public void markPartiesSynced(List<String> clientUuids) {
        if (clientUuids == null || clientUuids.isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            ContentValues cv = new ContentValues();
            cv.put("synced", 1);
            for (String uuid : clientUuids) {
                db.update(TABLE_PARTIES, cv, "client_uuid = ?", new String[]{uuid});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    public String deletePartieAndRecalculate(int id, int[][] etoilesOut, int[][] scoresOut) {
        SQLiteDatabase db = getWritableDatabase();
        String deletedUuid = null;
        boolean wasSynced = false;
        db.beginTransaction();
        try {
            Cursor c = null;
            try {
                c = db.query(TABLE_PARTIES, new String[]{"client_uuid", "synced"},
                        "id = ?", new String[]{String.valueOf(id)}, null, null, null);
                if (c.moveToFirst()) {
                    deletedUuid = c.getString(0);
                    wasSynced = c.getInt(1) == 1;
                }
            } finally {
                if (c != null) c.close();
            }

            if (deletedUuid == null) return null;

            db.delete(TABLE_PARTIES, "id = ?", new String[]{String.valueOf(id)});
            if (wasSynced) {
                ContentValues pending = new ContentValues();
                pending.put("client_uuid", deletedUuid);
                db.insertWithOnConflict(TABLE_PENDING_DELETES, null, pending, SQLiteDatabase.CONFLICT_IGNORE);
            }

            recalculateProgression(db, etoilesOut, scoresOut);
            db.setTransactionSuccessful();
            return deletedUuid;
        } finally {
            db.endTransaction();
        }
    }

    public void recalculateProgression(SQLiteDatabase db, int[][] etoilesOut, int[][] scoresOut) {
        for (int j = 0; j < 4; j++) {
            for (int n = 0; n < MiniJeu.NB_NIVEAUX; n++) {
                etoilesOut[j][n] = n == 0 ? 0 : VERROUILLE;
                scoresOut[j][n] = 0;
            }
        }
        Cursor c = null;
        try {
            c = db.query(TABLE_PARTIES,
                    new String[]{"mini_jeu_id", "niveau", "etoiles", "score"},
                    null, null, null, null, "niveau ASC, id ASC");
            while (c.moveToNext()) {
                int j = c.getInt(0);
                int n = c.getInt(1);
                int e = c.getInt(2);
                int s = c.getInt(3);
                if (j < 0 || j >= 4 || n < 1 || n > MiniJeu.NB_NIVEAUX) continue;
                int i = n - 1;
                if (etoilesOut[j][i] == VERROUILLE) etoilesOut[j][i] = 0;
                etoilesOut[j][i] = Math.max(etoilesOut[j][i], e);
                scoresOut[j][i] = Math.max(scoresOut[j][i], s);
                if (e >= 1 && i + 1 < MiniJeu.NB_NIVEAUX && etoilesOut[j][i + 1] == VERROUILLE) {
                    etoilesOut[j][i + 1] = 0;
                }
            }
        } finally {
            if (c != null) c.close();
        }
        for (int j = 0; j < 4; j++) {
            for (int n = 0; n < MiniJeu.NB_NIVEAUX; n++) {
                upsertProgression(db, j, n + 1, etoilesOut[j][n], scoresOut[j][n]);
            }
        }
    }

    // ------------------------------------------------------------------ Suppressions en attente

    public List<String> getPendingDeletes() {
        List<String> uuids = new ArrayList<>();
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.query(TABLE_PENDING_DELETES, new String[]{"client_uuid"}, null, null, null, null, null);
            while (c.moveToNext()) {
                uuids.add(c.getString(0));
            }
        } finally {
            if (c != null) c.close();
        }
        return uuids;
    }

    public int countPendingDeletes() {
        SQLiteDatabase db = getReadableDatabase();
        Cursor c = null;
        try {
            c = db.rawQuery("SELECT COUNT(*) FROM " + TABLE_PENDING_DELETES, null);
            return c.moveToFirst() ? c.getInt(0) : 0;
        } finally {
            if (c != null) c.close();
        }
    }

    public void removePendingDeletes(List<String> uuids) {
        if (uuids == null || uuids.isEmpty()) return;
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            for (String uuid : uuids) {
                db.delete(TABLE_PENDING_DELETES, "client_uuid = ?", new String[]{uuid});
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    // ------------------------------------------------------------------ Réinitialisation

    public void resetProgression(Joueur joueur) {
        SQLiteDatabase db = getWritableDatabase();
        db.beginTransaction();
        try {
            db.delete(TABLE_PARTIES, null, null);
            db.delete(TABLE_PENDING_DELETES, null, null);
            ContentValues badgeReset = new ContentValues();
            badgeReset.put("date_obtention", 0L);
            db.update(TABLE_BADGES, badgeReset, null, null);
            reinitialiserTableProgression(db);
            if (joueur != null) {
                ContentValues jcv = new ContentValues();
                jcv.put("serie_jours", 0);
                jcv.put("dernier_defi_jour", -1L);
                db.update(TABLE_JOUEUR, jcv, "id = 1", null);
            }
            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }
    }

    private Partie lirePartie(Cursor c) {
        return new Partie(
                c.getInt(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("client_uuid")),
                c.getInt(c.getColumnIndexOrThrow("mini_jeu_id")),
                c.getInt(c.getColumnIndexOrThrow("niveau")),
                c.getLong(c.getColumnIndexOrThrow("date")),
                c.getInt(c.getColumnIndexOrThrow("score")),
                c.getInt(c.getColumnIndexOrThrow("reussites")),
                c.getInt(c.getColumnIndexOrThrow("erreurs")),
                c.getInt(c.getColumnIndexOrThrow("duree")),
                c.getInt(c.getColumnIndexOrThrow("secondes_restantes")),
                c.getInt(c.getColumnIndexOrThrow("etoiles")),
                c.getInt(c.getColumnIndexOrThrow("terminee")) == 1,
                c.getInt(c.getColumnIndexOrThrow("defi")) == 1,
                c.getInt(c.getColumnIndexOrThrow("synced")) == 1
        );
    }
}
