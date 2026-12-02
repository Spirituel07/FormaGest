# Écarts : schéma, maquette, dépôt existant

## Dépôt GitHub existant (`Spirituel07/FormaGest`) vs schéma fourni

Le dépôt ne correspondait pas au document « Schéma de Base de Données » :

| Sujet | Dépôt existant | Schéma (appliqué ici) |
|-------|----------------|------------------------|
| Tables | 6 (`users`, `admins`, `students`, `instructors`, `courses`, `enrollments`) | 11 tables |
| Identifiants | UUID | `BIGSERIAL` |
| Rôles | `ADMIN`, `INSTRUCTOR`, `STUDENT` | `ADMIN`, `FORMATEUR`, `APPRENANT` |
| Profils | héritage JPA (JOINED) | tables `formateurs` et `participants` liées par `user_id` |
| Inscriptions | liées à un cours | liées à une **session** |
| Absents | — | `entreprises`, `categories`, `sessions`, `presences`, `evaluations`, `attestations` |

Ce projet repart donc du schéma (migration `V1__schema_initial.sql`). Une seule correction par rapport au document : `entreprises` est créée avant `participants`, qui la référence.

## Maquette vs schéma

- **Page Statistiques** : aucune table dédiée (calculable à partir des données existantes). Hors lot 1.
- **Fonction du participant** (« Responsable des opérations » dans le dossier de la maquette) : pas de colonne dans le schéma. Le dossier affiche l'entreprise à la place. Si vous la voulez, ajouter `fonction` à `participants` par une migration `V2`.
- **Photos de formateurs** : remplacées par des avatars à initiales (pas de colonne photo dans le schéma).
- **Nombre de formations d'un formateur** : calculé (formations dont il est référent), pas stocké.

## Choix d'implémentation

- **Code de formation** : préfixe de 3 lettres tiré du titre + durée sur 3 chiffres (`EXC-014`). Le préfixe est déduit automatiquement du premier mot significatif ; il peut donc différer de celui de la maquette (par exemple `PRI` au lieu de `PAR` pour « Prise de parole »).
- **Code de session** : préfixe de la formation + mois et année (`EXC-1126`).
- **Taux de remplissage** : inscriptions validées / capacité des sessions non annulées. **Taux de réussite** : évaluations « réussite » / évaluations notées. **Formations en cours** : formations ayant au moins une session non annulée sur le mois.
- **Connexion Apprenant** : le compte est reconnu mais l'espace apprenant n'existe pas encore ; un message l'indique.
- **Données de démonstration** : dates relatives à aujourd'hui (la session « en cours » commence le jour du premier démarrage) ; 40 participants au lieu de 248.
