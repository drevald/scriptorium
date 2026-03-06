-- Entry: one row per unique (lemma, src_lang, dump_src) triple
CREATE TABLE IF NOT EXISTS entry (
    id         BIGSERIAL    PRIMARY KEY,
    lemma      VARCHAR(512) NOT NULL,
    src_lang   VARCHAR(10)  NOT NULL,
    pos        VARCHAR(64),
    ipa        VARCHAR(512),
    etymology  TEXT,
    dump_src   VARCHAR(64)  NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_entry_lemma    ON entry (lower(lemma));
CREATE INDEX IF NOT EXISTS idx_entry_src_lang ON entry (src_lang);
CREATE UNIQUE INDEX IF NOT EXISTS idx_entry_lemma_lang_src ON entry (lower(lemma), src_lang, dump_src);

-- Definition: numbered senses for an entry
CREATE TABLE IF NOT EXISTS definition (
    id        BIGSERIAL PRIMARY KEY,
    entry_id  BIGINT NOT NULL REFERENCES entry(id) ON DELETE CASCADE,
    sense_num VARCHAR(16),
    gloss     TEXT NOT NULL,
    example   TEXT
);
CREATE INDEX IF NOT EXISTS idx_definition_entry ON definition (entry_id);

-- Translation: cross-language links
CREATE TABLE IF NOT EXISTS translation (
    id         BIGSERIAL    PRIMARY KEY,
    entry_id   BIGINT       NOT NULL REFERENCES entry(id) ON DELETE CASCADE,
    dest_lang  VARCHAR(10)  NOT NULL,
    word       VARCHAR(512) NOT NULL,
    romanized  VARCHAR(512),
    sense_ref  VARCHAR(16),
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_translation_entry    ON translation (entry_id);
CREATE INDEX IF NOT EXISTS idx_translation_destlang ON translation (dest_lang);
CREATE INDEX IF NOT EXISTS idx_translation_lookup   ON translation (dest_lang, entry_id);

-- Audio: pronunciation file references
CREATE TABLE IF NOT EXISTS audio_file (
    id          BIGSERIAL     PRIMARY KEY,
    entry_id    BIGINT        NOT NULL REFERENCES entry(id) ON DELETE CASCADE,
    filename    VARCHAR(512)  NOT NULL,
    commons_url VARCHAR(1024),
    data        BYTEA,
    lang_hint   VARCHAR(10),
    created_at  TIMESTAMPTZ   NOT NULL DEFAULT now()
);
CREATE INDEX IF NOT EXISTS idx_audio_entry    ON audio_file (entry_id);
CREATE INDEX IF NOT EXISTS idx_audio_filename ON audio_file (filename);
