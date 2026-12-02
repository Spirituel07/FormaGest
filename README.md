# FormaGest

Application de gestion de formations professionnelles : catalogue, sessions, formateurs et participants.

- **Backend** : Spring Boot 3.3 (Java 21), JDBC, Flyway, JWT, PostgreSQL 17
- **Frontend** : HTML / CSS / JavaScript sans étape de build, servi par Nginx
- **Déploiement** : Docker Compose (3 conteneurs : `db`, `app`, `web`)

## Fonctionnalités livrées (lot 1)

Les 5 premières entrées du menu de la maquette, plus l'écran de connexion qui les protège :

| # | Fonctionnalité | Page |
|---|----------------|------|
| 0 | Connexion (Admin / Formateur / Apprenant) | `login.html` |
| 1 | Tableau de bord | `index.html` |
| 2 | Formations (liste, création, modification, publication) | `formations.html`, `formation.html` |
| 3 | Sessions | `sessions.html` |
| 4 | Formateurs | `formateurs.html` |
| 5 | Participants (liste et dossier) | `participants.html` |

Les entrées *Inscriptions, Planning, Présences, Évaluations, Statistiques* sont visibles dans le menu avec la mention « Bientôt » : leurs tables existent déjà en base (migration V1) mais pas leurs écrans.

## Démarrer

```bash
cp .env.example .env        # puis adapter DB_PASSWORD et JWT_SECRET
docker compose up --build
```

| Service | URL |
|---------|-----|
| Application (frontend) | http://localhost:3000 |
| API (tests Postman / curl) | http://localhost:8080/api |
| Base PostgreSQL | `localhost:5433` |

**Compte de démonstration** : `camille.martin@academieforma.fr`, profil **Admin**, mot de passe = valeur de `SEED_PASSWORD` dans `.env` (`Formagest2026!` dans `.env.example`).
Les formateurs (`s.laurent@academieforma.fr`, …) et participants de démonstration ont le même mot de passe.

Les données de démonstration ne sont créées que si la table `users` est vide. En production : `SEED_DEMO_DATA=false`, secret JWT aléatoire de 32 caractères minimum, mot de passe de base robuste.

Repartir d'une base vide : `docker compose down -v`.

## Structure

```
formagest/
├── backend/            API Spring Boot (propriétaire : développeur backend)
│   └── src/main/java/com/formagest/
│       ├── auth/ config/ common/          socle (JWT, sécurité, erreurs)
│       ├── dashboard/ formation/ session/ formateur/ participant/   une fonctionnalité = un paquet
│       ├── ref/                           catégories, entreprises
│       └── seed/                          données de démonstration
├── frontend/           pages et scripts (propriétaire : développeur frontend)
│   ├── *.html          une page par écran
│   ├── js/app.js       noyau partagé (API, session, mise en page, composants)
│   ├── js/<page>.js    un script par page
│   └── css/app.css     feuille de style unique
├── docs/
│   ├── API.md          contrat d'API entre backend et frontend
│   └── ECARTS.md       écarts entre schéma, maquette et implémentation
├── compose.yaml
└── CONTRIBUTING.md     organisation du travail à deux
```

## Tests

`backend/src/test` contient un test unitaire sur la génération des codes (`mvn test` dans `backend/`). Les services JDBC n'ont pas encore de tests d'intégration : l'ajout de Testcontainers est la suite logique.
