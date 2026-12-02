CREATE TABLE presences (
    id              BIGSERIAL    PRIMARY KEY,
    inscription_id  BIGINT       NOT NULL UNIQUE REFERENCES inscriptions(id) ON DELETE CASCADE,
    present         BOOLEAN      NOT NULL DEFAULT FALSE,
    date_saisie     TIMESTAMP,
    saisie_par      BIGINT       REFERENCES users(id) ON DELETE SET NULL,
    justification   TEXT,
    created_at      TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE evaluations (
    id              BIGSERIAL      PRIMARY KEY,
    inscription_id  BIGINT         NOT NULL UNIQUE REFERENCES inscriptions(id) ON DELETE CASCADE,
    note            DECIMAL(4,1)   CHECK (note BETWEEN 0 AND 20),
    resultat        VARCHAR(20)    NOT NULL DEFAULT 'NON_EVALUE' CHECK (resultat IN ('REUSSITE','ECHEC','NON_EVALUE')),
    commentaire     TEXT,
    evaluee_par     BIGINT         REFERENCES users(id) ON DELETE SET NULL,
    date_evaluation TIMESTAMP,
    created_at      TIMESTAMP      NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMP
);