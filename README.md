# MémoFlash — TP1 Android (Partie 3)

Jeu mobile de mémoire et de concentration développé en **Java + XML** (template *Empty Views Activity*)
dans le cadre du module Développement mobile (EMSI, 2026-2027, Mme Salma OUSSAHI).

Groupe : BOURAHLA Amine · AIT ALAYA Yassine · MOURAD Adam · EL ABHAR Ghali

> Chaque fichier Java et XML contient l'en-tête demandé (projet, fichier, description, responsables).
> Les quatre membres y sont listés par défaut : **gardez seulement le ou les responsables réels de chaque fichier.**

## Ouvrir et générer l'APK

1. Android Studio → *File › Open* → choisir le dossier `MemoFlash`.
2. Laisser Gradle se synchroniser (AGP 8.7.3, Gradle 8.9, compileSdk 34, minSdk 26 = Android 8.0).
3. Lancer sur un émulateur ou un téléphone (▶ Run).
4. APK installable : *Build › Build Bundle(s) / APK(s) › Build APK(s)* → `app/build/outputs/apk/debug/app-debug.apk`.

Une fois le projet poussé sur GitHub, le workflow `.github/workflows/build-apk.yml` compile aussi l'APK
automatiquement (onglet **Actions** → dernière exécution → artefact `MemoFlash-apk`).

## Les 9 écrans (fiche de conception, section 8)

| Écran | Activité | Layout |
|---|---|---|
| Splash | `ui/SplashActivity` | `activity_splash.xml` (FrameLayout) |
| Création du profil | `ui/ProfileActivity` | `activity_profile.xml` (TableLayout des 8 avatars) |
| Accueil | `ui/MainActivity` | `activity_main.xml` (ConstraintLayout) |
| Niveaux | `ui/LevelsActivity` | `activity_levels.xml` (GridView) |
| Partie | `ui/GameActivity` | `activity_game.xml` (FrameLayout plateau + voile) |
| Résultat | `ui/ResultActivity` | `activity_result.xml` (FrameLayout + TableLayout) |
| Statistiques | `ui/StatsActivity` | `activity_stats.xml` + `header_statistiques.xml` |
| Badges | `ui/BadgesActivity` | `activity_badges.xml` (GridView) |
| Classement | `ui/LeaderboardActivity` | `activity_leaderboard.xml` (Volley) |
| Paramètres | `ui/SettingsActivity` | `activity_settings.xml` |

Les 4 mini-jeux sont jouables, avec 10 niveaux chacun (package `game`) :
**Paires**, **Séquence lumineuse**, **Grille flash** et **Couleur piège**. On y retrouve la mémorisation,
le compte à rebours de 3 s, la pause qui masque le plateau, l'arrêt à la 3ᵉ erreur (Séquence, Grille),
la formule de score de la fiche (section 2.4), les étoiles, le déblocage du niveau suivant, le défi du jour et les badges.

## Correspondance avec la Partie 3 du TP

**1. Composants et conteneurs**
- TextView, EditText, Button, ImageView, ImageButton, RadioButton/RadioGroup, CheckBox, Spinner, SwitchCompat, ProgressBar, RatingBar, ListView, GridView.
- LinearLayout (partout), ConstraintLayout (`activity_main.xml`), FrameLayout (`activity_splash`, `activity_game`, `activity_result`), TableLayout (avatars, détail du résultat, précision par mini-jeu, plateaux de jeu).

**2. Données fictives**
- Initialisées dans le code Java : `data/DataRepository.java` (ArrayList de mini-jeux, parties, badges ; tableaux d'étoiles) et `game/MoteurPaires.java` (symboles).
- ListView + ArrayAdapter : mini-jeux (`adapter/MiniJeuAdapter`) et historique (`adapter/PartieAdapter`) ; GridView + ArrayAdapter : niveaux et badges ; Spinner + ArrayAdapter : filtre des statistiques et langue.
- Sélection d'un élément → détails : niveau (AlertDialog « Jouer »), partie de l'historique, badge.
- Actualisation après modification : `notifyDataSetChanged()` après une partie (onResume de l'accueil et des niveaux), après suppression d'une partie, au changement de filtre.

**3. Navigation et Intent**
- Navigation explicite entre les 9 activités avec `Intent`.
- `putExtra()` / `getStringExtra()` : pseudo du Profil vers l'Accueil ; `getIntExtra()` / `getBooleanExtra()` : mini-jeu, niveau, défi, score transmis jusqu'à l'écran Résultat.
- Écouteurs : `setOnClickListener`, `setOnItemClickListener`, `setOnItemLongClickListener`, `setOnItemSelectedListener`, `setOnCheckedChangeListener`.
- Bouton retour de la Toolbar et bouton retour système (`OnBackPressedCallback`) gérés partout.

**4. Ressources**
- `strings.xml`, `colors.xml` (+ `values-night/colors.xml` pour le thème sombre), `arrays.xml`, `themes.xml`.
- `drawable/` : 20 formes `shape` (cartes, pastilles, cases, avatars, dégradés…) et icônes vectorielles, logo et icône adaptative.
- Thème Material `Theme.MemoFlash` (DayNight) appliqué à toute l'application, clair/sombre réglable dans les Paramètres.

**5. Menus et boîtes de dialogue**
- Toolbar (titre de l'écran + actions) sur chaque écran.
- Options Menu : accueil (`menu_main` : statistiques, badges, paramètres, à propos, quitter), niveaux, partie, résultat.
- PopupMenu : appui long sur un mini-jeu (accueil), sur une partie (statistiques), choix de l'avatar (paramètres).
- AlertDialog : quitter, règles, pause (Reprendre / Recommencer / Abandonner), abandon, suppression, réinitialisation, niveau verrouillé, public visé.
- DatePickerDialog : date de naissance (profil). TimePickerDialog : heure du rappel quotidien (paramètres).

**6. Cycle de vie**
- `GameActivity` redéfinit `onCreate`, `onStart`, `onRestart`, `onResume`, `onPause`, `onStop`, `onDestroy` et `onSaveInstanceState`.
- Chaque appel est écrit dans Logcat (filtre `CycleVie_GameActivity`) et affiché en bas de l'écran de partie.
- `onPause` met automatiquement la partie en pause (chronomètre arrêté, plateau masqué) ; `onResume` affiche la fenêtre de pause.
- **Test de la rotation** : lancer une partie de Paires, trouver une paire, tourner l'écran → l'activité est recréée, le temps, les réussites, les erreurs et le plateau sont restaurés et la partie reprend en pause (message « Partie restaurée… »). On voit dans le bandeau la suite `onPause → onSaveInstanceState → onStop → onDestroy → onCreate → onStart → onResume`.

## Remarque sur les choix techniques

La fiche de conception prévoyait Flutter ; le TP impose Java et XML, donc l'application suit le TP et garde la même
organisation en couches : `ui` (présentation), `game` (moteurs de jeu), `model` (classes du diagramme de classes :
Joueur, Partie, Niveau, MiniJeu, Badge, Parametres, Statistique) et `data` (données).
## Backend ajouté (SQLite + SharedPreferences + Volley + API REST)

L'application fonctionne désormais en mode **offline-first** :

- **Persistance locale SQLite** (`data/MemoFlashDbHelper.java`, base `memoflash.db`) :
  - Tables : `joueur`, `mini_jeux`, `progression`, `parties`, `badges`, `pending_deletes` (avec clés étrangères et index).
  - Sauvegarde immédiate du profil, des parties, de la progression (étoiles / meilleurs scores / déblocage des niveaux), des badges et de la série quotidienne (incrémentée au plus une fois par jour UTC).
  - Suppression d'une partie avec **recalcul automatique** de la progression (`etoiles`, `meilleur_score`, verrouillage) et mise en file d'attente de la suppression distante.
  - Les données fictives en mémoire ont été retirées (base propre au premier lancement).
- **Préférences locales** (`data/PreferencesManager.java`, `SharedPreferences`) :
  - Son, vibrations, langue, thème, mode daltonien, rappel quotidien, URL du serveur, auto-sync, token Bearer et date de dernière synchronisation.
- **Client HTTP Volley** (`com.android.volley:volley:1.2.1`, package `network/`) :
  - `ApiClient.java` (Singleton `RequestQueue`, retry policy, Bearer token, gestion claire des erreurs réseau/JSON).
  - `ApiEndpoints.java` et `MemoFlashApiService.java` : test serveur (`/api/health`), inscription (`/api/players`), synchronisation groupée idempotente (`/api/games/sync`), réinitialisation (`/api/progression/reset`) et classement (`/api/leaderboard`).
  - Nouvel écran `ui/LeaderboardActivity.java` (accessible depuis le menu de l'accueil) et section **Serveur & synchronisation (Volley)** dans `SettingsActivity`.
- **Serveur API REST** (`backend/server.js`) :
  - Node.js 22.5+ (zéro dépendance externe : `node:http`, `node:crypto`, `node:sqlite`), recalcul des scores côté serveur, authentification Bearer par token haché SHA-256.
  - Lancer en local : `cd backend && npm start` (tests : `cd backend && npm test`).
  - URL par défaut dans l'émulateur Android : `http://10.0.2.2:3000` (voir `backend/README.md`).

> **Note** : le rappel quotidien deviendra une vraie notification avec les API Android dans une prochaine étape.
