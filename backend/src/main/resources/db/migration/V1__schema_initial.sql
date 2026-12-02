-- ════════════════════════════════════════════════════════════════
--  FormaGest - schéma initial (conforme au document "Schéma de Base de Données")
--  11 tables · 4 domaines : authentification, catalogue, planning, opérations
--  L'ordre de création diffère du document : entreprises est créée avant
--  participants, qui la référence.
-- ════════════════════════════════════════════════════════════════

-- ── Authentification ───────────────────────────────────────────
CREATE TABLE users (
    id          BIGSERIAL    PRIMARY KEY,
    first_name  VARCHAR(50)  NOT NULL,
    last_name   VARCHAR(50)  NOT NULL,
    email       VARCHAR(100) NOT NULL UNIQUE,
    password    VARCHAR(255) NOT NULL,
    role        VARCHAR(20)  NOT NULL
                CHECK (role IN ('ADMIN', 'FORMATEUR', 'APPRENANT')),
    enabled     BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMP
);
CREATE INDEX idx_users_email ON users(email);

-- ── Catalogue (partie 1) ───────────────────────────────────────
CREATE TABLE entreprises (
    id              BIGSERIAL    PRIMARY KEY,
    nom             VARCHAR(100) NOT NULL UNIQUE,
    secteur         VARCHAR(100),
    ville           VARCHAR(100),
    email_contact   VARCHAR(100),
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE categories (
    id          BIGSERIAL    PRIMARY KEY,
    nom         VARCHAR(100) NOT NULL UNIQUE,
    description TEXT,
    couleur     VARCHAR(10),
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ── Authentification (profils étendus) ─────────────────────────
CREATE TABLE formateurs (
    id              BIGSERIAL    PRIMARY KEY,
    user_id         BIGINT       NOT NULL UNIQUE
                    REFERENCES users(id) ON DELETE CASCADE,
    specialite      VARCHAR(100),
    telephone       VARCHAR(20),
    disponibilite   VARCHAR(20)  NOT NULL DEFAULT 'DISPONIBLE'
                    CHECK (disponibilite IN ('DISPONIBLE','EN_SESSION','INDISPONIBLE')),
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP
);

CREATE TABLE participants (
    id              BIGSERIAL    PRIMARY KEY,
    user_id         BIGINT       NOT NULL UNIQUE
                    REFERENCES users(id) ON DELETE CASCADE,
    entreprise_id   BIGINT
                    REFERENCES entreprises(id) ON DELETE SET NULL,
    telephone       VARCHAR(20),
    ville           VARCHAR(100),
    statut          VARCHAR(20)  NOT NULL DEFAULT 'ACTIF'
                    CHECK (statut IN ('ACTIF','INACTIF')),
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP
);
CREATE INDEX idx_participants_entreprise ON participants(entreprise_id);

-- ── Catalogue (partie 2) ───────────────────────────────────────
CREATE TABLE formations (
    id              BIGSERIAL       PRIMARY KEY,
    code            VARCHAR(20)     NOT NULL UNIQUE,
    titre           VARCHAR(200)    NOT NULL,
    description     TEXT,
    categorie_id    BIGINT
                    REFERENCES categories(id) ON DELETE SET NULL,
    niveau          VARCHAR(30)
                    CHECK (niveau IN ('FONDAMENTAUX','PERFECTIONNEMENT','EXPERT')),
    duree_heures    INTEGER         NOT NULL CHECK (duree_heures > 0),
    prix_ht         DECIMAL(10,2)   NOT NULL CHECK (prix_ht >= 0),
    format          VARCHAR(20)     NOT NULL DEFAULT 'PRESENTIEL'
                    CHECK (format IN ('PRESENTIEL','DISTANCE','HYBRIDE')),
    statut          VARCHAR(20)     NOT NULL DEFAULT 'BROUILLON'
                    CHECK (statut IN ('PUBLIEE','BROUILLON')),
    formateur_id    BIGINT
                    REFERENCES formateurs(id) ON DELETE SET NULL,
    created_at      TIMESTAMP       NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP
);
CREATE INDEX idx_formations_categorie ON formations(categorie_id);
CREATE INDEX idx_formations_formateur ON formations(formateur_id);
CREATE INDEX idx_formations_statut    ON formations(statut);

-- ── Planning ───────────────────────────────────────────────────
CREATE TABLE sessions (
    id              BIGSERIAL    PRIMARY KEY,
    code            VARCHAR(20)  NOT NULL UNIQUE,
    formation_id    BIGINT       NOT NULL
                    REFERENCES formations(id) ON DELETE RESTRICT,
    formateur_id    BIGINT
                    REFERENCES formateurs(id) ON DELETE SET NULL,
    date_debut      DATE         NOT NULL,
    date_fin        DATE         NOT NULL,
    heure_debut     TIME         NOT NULL DEFAULT '09:00',
    heure_fin       TIME         NOT NULL DEFAULT '17:00',
    lieu            VARCHAR(200),
    salle           VARCHAR(100),
    capacite_max    INTEGER      NOT NULL CHECK (capacite_max > 0),
    statut          VARCHAR(20)  NOT NULL DEFAULT 'A_VENIR'
                    CHECK (statut IN ('A_VENIR','EN_COURS','CONFIRMEE','TERMINEE','ANNULEE')),
    seuil_reussite  INTEGER      NOT NULL DEFAULT 10
                    CHECK (seuil_reussite BETWEEN 0 AND 20),
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP,
    CONSTRAINT chk_session_dates CHECK (date_fin >= date_debut)
);
CREATE INDEX idx_sessions_formation ON sessions(formation_id);
CREATE INDEX idx_sessions_formateur ON sessions(formateur_id);
CREATE INDEX idx_sessions_dates     ON sessions(date_debut, date_fin);
CREATE INDEX idx_sessions_statut    ON sessions(statut);

-- ── Opérations ─────────────────────────────────────────────────
CREATE TABLE inscriptions (
    id                  BIGSERIAL    PRIMARY KEY,
    participant_id      BIGINT       NOT NULL
                        REFERENCES participants(id) ON DELETE RESTRICT,
    session_id          BIGINT       NOT NULL
                        REFERENCES sessions(id) ON DELETE RESTRICT,
    date_inscription    TIMESTAMP    NOT NULL DEFAULT NOW(),
    statut              VARCHAR(20)  NOT NULL DEFAULT 'EN_ATTENTE'
                        CHECK (statut IN ('EN_ATTENTE','VALIDEE','ANNULEE')),
    validee_par         BIGINT
                        REFERENCES users(id) ON DELETE SET NULL,
    date_validation     TIMESTAMP,
    notes               TEXT,
    created_at          TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMP,
    CONSTRAINT uq_inscription UNIQUE (participant_id, session_id)
);
CREATE INDEX idx_inscriptions_participant ON inscriptions(participant_id);
CREATE INDEX idx_inscriptions_session     ON inscriptions(session_id);
CREATE INDEX idx_inscriptions_statut      ON inscriptions(statut);

CREATE TABLE presences (
    id              BIGSERIAL    PRIMARY KEY,
    inscription_id  BIGINT       NOT NULL UNIQUE
                    REFERENCES inscriptions(id) ON DELETE CASCADE,
    present         BOOLEAN      NOT NULL DEFAULT FALSE,
    date_saisie     TIMESTAMP,
    saisie_par      BIGINT
                    REFERENCES users(id) ON DELETE SET NULL,
    justification   TEXT,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE evaluations (
    id              BIGSERIAL    PRIMARY KEY,
    inscription_id  BIGINT       NOT NULL UNIQUE
                    REFERENCES inscriptions(id) ON DELETE CASCADE,
    note            DECIMAL(4,1)
                    CHECK (note BETWEEN 0 AND 20),
    resultat        VARCHAR(20)  NOT NULL DEFAULT 'NON_EVALUE'
                    CHECK (resultat IN ('REUSSITE','ECHEC','NON_EVALUE')),
    commentaire     TEXT,
    evaluee_par     BIGINT
                    REFERENCES users(id) ON DELETE SET NULL,
    date_evaluation TIMESTAMP,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP
);

CREATE TABLE attestations (
    id              BIGSERIAL    PRIMARY KEY,
    inscription_id  BIGINT       NOT NULL UNIQUE
                    REFERENCES inscriptions(id) ON DELETE CASCADE,
    numero          VARCHAR(50)  NOT NULL UNIQUE,
    date_generation TIMESTAMP    NOT NULL DEFAULT NOW(),
    date_envoi      TIMESTAMP,
    envoye_par      BIGINT
                    REFERENCES users(id) ON DELETE SET NULL,
    fichier_path    VARCHAR(500),
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);
