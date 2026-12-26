# MémoFlash Backend (Node.js + SQLite)

API REST légère **sans dépendance externe** (utilise `node:http`, `node:crypto` et `node:sqlite`) conçue pour fonctionner avec le client **Volley** de l'application Android MémoFlash.

## Prérequis

- Node.js **22.5+** (testé avec Node 25). Aucun `npm install` nécessaire.

## Lancement

```bash
cd backend
npm start
```

Par défaut, le serveur écoute sur `http://0.0.0.0:3000` et crée automatiquement la base SQLite dans `backend/data/memoflash_server.db`.

Variables d'environnement optionnelles :
- `PORT` (défaut : `3000`)
- `HOST` (défaut : `0.0.0.0`)
- `DB_PATH` (défaut : `backend/data/memoflash_server.db`)

## URL à saisir dans l'application Android (Paramètres)

- **Émulateur Android** : `http://10.0.2.2:3000` (valeur par défaut)
- **Téléphone réel sur le même Wi-Fi** : `http://<IP_LOCALE_DU_PC>:3000` (ex. `http://192.168.1.42:3000`)

## Endpoints REST

| Méthode | Route | Auth | Description |
|---|---|---|---|
| `GET` | `/api/health` | Non | État du serveur et de la base SQLite |
| `POST` | `/api/players` | Non | Enregistre un profil joueur et renvoie un Bearer token |
| `GET` | `/api/players/me` | Bearer | Récupère le profil, la progression et les badges |
| `PUT` | `/api/players/me` | Bearer | Met à jour le profil (pseudo, avatar, série) |
| `GET` | `/api/games` | Bearer | Liste les parties (`?miniJeuId=&jours=`) |
| `POST` | `/api/games` | Bearer | Enregistre une partie (score recalculé côté serveur) |
| `POST` | `/api/games/sync` | Bearer | Synchronisation groupée idempotente (ajouts + suppressions) |
| `DELETE` | `/api/games/:clientUuid` | Bearer | Supprime une partie et recalcule la progression |
| `POST` | `/api/progression/reset` | Bearer | Réinitialise la progression du joueur |
| `GET` | `/api/leaderboard` | Non | Classement global (`?miniJeuId=-1&limit=20`) |

## Tests

```bash
cd backend
npm test
```
