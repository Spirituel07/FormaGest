CREATE TABLE categories (
    id          BIGSERIAL    PRIMARY KEY,
    nom         VARCHAR(100) NOT NULL UNIQUE, 
    descriptions TEXT,
    couleur     VARCHAR(10),
    created_at  TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE formations (
    id            BIGSERIAL      PRIMARY KEY,
    code          VARCHAR(20)    NOT NULL UNIQUE,
    titre         VARCHAR(200)   NOT NULL,
    descriptions   TEXT,
    categorie_id  BIGINT         REFERENCES categories(id) ON DELETE SET NULL,
    niveau        VARCHAR(30)    CHECK (niveau IN ('FONDAMENTAUX','PERFECTIONNEMENT','EXPERT')),
    duree_heures  INTEGER        NOT NULL CHECK (duree_heures > 0),
    prix_ht       DECIMAL(10,2)  NOT NULL CHECK (prix_ht >= 0),
    format        VARCHAR(20)    NOT NULL DEFAULT 'PRESENTIEL' CHECK (format IN ('PRESENTIEL','DISTANCE','HYBRIDE')),
    statut        VARCHAR(20)    NOT NULL DEFAULT 'BROUILLON' CHECK (statut IN ('PUBLIEE','BROUILLON')),
    formateur_id  BIGINT         REFERENCES formateurs(id) ON DELETE SET NULL,
    created_at    TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMP
);

CREATE INDEX idx_formations_categorie ON formations(categorie_id);
CREATE INDEX idx_formations_formateur ON formations(formateur_id);
CREATE INDEX idx_formations_statut    ON formations(statut);