# Travailler à deux sur FormaGest

Le projet est découpé pour que deux personnes avancent en parallèle sans se marcher dessus.

## Répartition proposée

| Qui | Dossier | Ne touche pas à |
|-----|---------|-----------------|
| Développeur backend | `backend/` | `frontend/` |
| Développeur frontend | `frontend/` | `backend/` |
| Les deux | `docs/API.md`, `compose.yaml`, `README.md` | |

Le **contrat d'API** (`docs/API.md`) est la seule frontière entre les deux : si un champ ou une route change, on met à jour ce fichier **dans la même branche** et on prévient l'autre.

## Travailler sans attendre l'autre

- Le frontend est indépendant du backend : il appelle `/api/...` en même origine. Avec `docker compose up`, Nginx redirige `/api` vers le conteneur `app`.
- Le frontend peut aussi tourner sans backend : un serveur de maquette qui répond selon `docs/API.md` suffit.
- Le backend se teste sans frontend avec Postman ou curl sur `http://localhost:8080/api` (connexion via `POST /api/auth/login`, puis en-tête `Authorization: Bearer <token>`).
- Modifier le frontend ne demande **pas** de reconstruire le backend : `docker compose up --build web`.

## Git

```bash
git checkout -b feature/sessions-filtre-lieu     # une branche par tâche
# ... travail ...
git push -u origin feature/sessions-filtre-lieu  # puis pull request, relue par l'autre
```

- Branche `main` protégée : on y passe uniquement par pull request.
- Préfixes : `feature/`, `fix/`, `docs/`. Une branche = un sujet, courte vie.
- Commits en français ou en anglais, à l'impératif, un sujet par commit (« Ajoute le filtre par lieu sur les sessions »).
- Ne jamais committer `.env` (déjà ignoré) ni de secret.
- Avant de pousser : `git pull --rebase origin main`.

## Où modifier quoi

| Je veux… | Backend | Frontend |
|----------|---------|----------|
| Ajouter un champ à une formation | `formation/FormationDtos.java`, `FormationService.java`, nouvelle migration `V2__…sql` | `js/formation.js`, `js/formations.js` |
| Ajouter une fonctionnalité (ex. Inscriptions) | nouveau paquet `inscription/` (Dtos, Service, Controller) | `inscriptions.html` + `js/inscriptions.js`, passer l'entrée à `true` dans `NAV` de `js/app.js` |
| Changer le style | — | `css/app.css` (variables en tête de fichier) |
| Modifier le schéma | **nouvelle** migration `V<n>__description.sql` | — |

## Règles à respecter

**Base de données** : ne jamais modifier une migration déjà appliquée (`V1`, `V2`, …). Toute évolution passe par une nouvelle migration, sinon Flyway refuse de démarrer chez l'autre développeur. En cas de conflit de numéro de migration entre deux branches, le second à fusionner renumérote.

**Sécurité** : lecture (`GET`) autorisée aux profils Admin et Formateur, écriture réservée à l'Admin (`config/SecurityConfig.java`). Toute nouvelle route sous `/api/**` est protégée par défaut. Côté frontend, toujours échapper les données affichées avec `FG.esc()`.

**Conventions backend** : un paquet par fonctionnalité (`Dtos`, `Service`, `Controller`), SQL paramétré uniquement (jamais de concaténation de valeurs), validation par annotations sur les `Request`, erreurs métier via `ApiException`.

**Conventions frontend** : une page = un `.html` + un `js/<page>.js` ; composants partagés dans `js/app.js` (objet `FG`) ; pas de dépendance externe.

## Prochains lots possibles (à se répartir)

1. **Inscriptions** : validation des demandes (alimente « Inscriptions à valider » du tableau de bord).
2. **Présences** et **Évaluations** : saisie par session (tables `presences`, `evaluations` prêtes).
3. **Attestations** : génération et envoi (table `attestations` prête).
4. **Planning** (vue calendrier) et **Statistiques**.
5. Espaces **Formateur** et **Apprenant** (la connexion existe déjà pour ces profils, sans écran).
6. Tests d'intégration (Testcontainers) et intégration continue.
