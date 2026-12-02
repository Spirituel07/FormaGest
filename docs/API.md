# Contrat d'API

Base : `/api`. Format : JSON, dates ISO (`2026-12-02`), heures `HH:mm`.
Authentification : en-tête `Authorization: Bearer <accessToken>` (sauf mention « public »).
Droits : `GET` → ADMIN et FORMATEUR ; `POST/PUT/PATCH/DELETE` → ADMIN uniquement. `401` si non connecté, `403` si profil insuffisant.

**Erreurs** : `{ "message": "…", "errors": { "champ": "message" } }` (`errors` présent pour les erreurs de validation, statut `400`). `404` ressource introuvable, `409` conflit (doublon, ressource encore utilisée).

**Pagination** : `?page=0&size=8` → `{ items, total, page, size }` (+ champs propres à la ressource).

## Authentification

| Méthode | Route | Corps / réponse |
|---------|-------|-----------------|
| POST | `/auth/login` (public) | `{ email, password, role: "ADMIN"\|"FORMATEUR"\|"APPRENANT" }` → `{ accessToken, user: { id, firstName, lastName, email, role } }`. `401 "Identifiants invalides"` si e-mail, mot de passe ou profil incorrect. |
| GET | `/auth/me` | → `user` |
| GET | `/public/stats` (public) | → `{ formationsPubliees, apprenantsActifs }` |

## Tableau de bord

`GET /dashboard?year=2026` →
```json
{ "year": 2026, "years": [2026, 2025], "moisCourant": "novembre", "moisPrecedent": "octobre",
  "kpis": { "formationsEnCours": {"value": 12, "delta": 2}, "inscrits": 248,
            "tauxRemplissage": {"value": 78, "delta": 6}, "tauxReussite": {"value": 94, "delta": 3} },
  "chart": { "year": 2026, "previousYear": 2025,
             "months": [{ "month": 6, "label": "juin", "current": 40, "previous": 34 }] },
  "todo": { "inscriptionsAValider": 4, "sessionsAPreparer": 2, "attestationsAEnvoyer": 11, "attestationsSousTitre": "…" },
  "prochainesSessions": [ /* Session */ ] }
```
`value`/`delta` peuvent être `null` (pas de données).

## Référentiels

| Méthode | Route | Réponse |
|---------|-------|---------|
| GET | `/categories` | `[{ id, nom, description, couleur }]` |
| GET | `/entreprises` | `[{ id, nom, secteur, ville }]` |
| POST | `/entreprises` | `{ nom, secteur?, ville? }` → `201` entreprise |

## Formations

`Formation` : `{ id, code, titre, description, categorieId, categorieNom, niveau, dureeHeures, prixHt, format, statut, formateurId, formateurNom, formateurSpecialite }`
`niveau` : `FONDAMENTAUX | PERFECTIONNEMENT | EXPERT` · `format` : `PRESENTIEL | DISTANCE | HYBRIDE` · `statut` : `PUBLIEE | BROUILLON`

| Méthode | Route | Détail |
|---------|-------|--------|
| GET | `/formations?search&categorieId&formateurId&statut&page&size` | → `{ items, total, page, size, counts: { toutes, publiees, brouillons } }` (`counts` ignore les filtres) |
| GET | `/formations/{id}` | → `Formation` |
| POST | `/formations` | `{ titre*, description*, categorieId*, niveau, dureeHeures*, prixHt*, format*, formateurId*, statut }` → `201`. Le `code` est généré (ex. `EXC-014`). |
| PUT | `/formations/{id}` | même corps ; le code ne change pas |
| PATCH | `/formations/{id}/statut` | `{ statut }` |
| DELETE | `/formations/{id}` | `409` si la formation a des sessions |

## Sessions

`Session` : `{ id, code, formationId, formationTitre, formationCode, formateurId, formateurNom, dateDebut, dateFin, heureDebut, heureFin, lieu, salle, capaciteMax, inscrits, statut, seuilReussite }`
`statut` : `A_VENIR | CONFIRMEE | EN_COURS | TERMINEE | ANNULEE` · `inscrits` = inscriptions `VALIDEE`.

| Méthode | Route | Détail |
|---------|-------|--------|
| GET | `/sessions?search&mois=AAAA-MM&lieu&statut&onglet&page&size` | `onglet` : `en-cours`, `a-venir` (A_VENIR + CONFIRMEE), `terminees`. `mois` : sessions chevauchant le mois. → `{ items, total, page, size, stats: { sessions, participantsInscrits, placesDisponibles }, tabs: { toutes, enCours, aVenir, terminees } }` (`stats` et `tabs` dépendent du mois seul) |
| GET | `/sessions/lieux` | liste des lieux distincts |
| GET | `/sessions/{id}` | → `Session` |
| POST | `/sessions` | `{ formationId*, formateurId?, dateDebut*, dateFin*, heureDebut?, heureFin?, lieu?, salle?, capaciteMax*, statut?, seuilReussite? }` → `201`. Code généré (ex. `EXC-1126`). `409` si le formateur anime déjà une session sur la période. |
| PUT | `/sessions/{id}` | même corps ; `400` si capacité < inscrits |
| PATCH | `/sessions/{id}/statut` | `{ statut }` |
| DELETE | `/sessions/{id}` | `409` s'il existe des inscriptions |

## Formateurs

`Formateur` : `{ id, userId, firstName, lastName, email, specialite, telephone, disponibilite, nbFormations, prochaineSession: { id, titre, dateDebut, dateFin, lieu } | null }`
`disponibilite` : `DISPONIBLE | EN_SESSION | INDISPONIBLE`

| Méthode | Route | Détail |
|---------|-------|--------|
| GET | `/formateurs?search&specialite&disponibilite` | → `{ items, total }` (non paginé) |
| GET | `/formateurs/specialites` | liste des spécialités |
| GET | `/formateurs/{id}` | → `{ formateur, sessions: [{ id, code, titre, dateDebut, dateFin, lieu, statut }] }` |
| POST | `/formateurs` | `{ firstName*, lastName*, email*, password* (8-72), specialite?, telephone?, disponibilite? }` → `201` (crée le compte, profil FORMATEUR) |
| PUT | `/formateurs/{id}` | même corps ; `password` facultatif (omettre ou `null` pour ne pas le changer) |
| DELETE | `/formateurs/{id}` | supprime le compte ; formations et sessions conservées sans formateur |

## Participants

`Participant` : `{ id, userId, firstName, lastName, email, entrepriseId, entrepriseNom, telephone, ville, statut, nbFormations }` · `statut` : `ACTIF | INACTIF` (un participant inactif ne peut plus se connecter).

| Méthode | Route | Détail |
|---------|-------|--------|
| GET | `/participants?search&entrepriseId&statut&page&size` | → `{ items, total, page, size }`, triés par activité récente |
| GET | `/participants/{id}` | → `{ participant, historique: [{ sessionId, formationTitre, dateDebut, dateFin, sessionStatut, inscriptionStatut, resultat, note }] }` (`resultat` : `REUSSITE \| ECHEC \| NON_EVALUE \| null`) |
| POST | `/participants` | `{ firstName*, lastName*, email*, password* (8-72), entrepriseId?, telephone?, ville?, statut? }` → `201` |
| PUT | `/participants/{id}` | même corps ; `password` facultatif |
| DELETE | `/participants/{id}` | `409` s'il a des inscriptions (le passer en `INACTIF`) |
