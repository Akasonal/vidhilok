-- Vidhilok content database: texts, festivals, services and prices.
-- Text shown to users is JSON with one entry per language: {"mai":"…","hi":"…","en":"…"}.

PRAGMA foreign_keys = ON;

CREATE TABLE books (
  id          TEXT PRIMARY KEY,                 -- e.g. 'hanuman-chalisa'
  title       TEXT NOT NULL CHECK (json_valid(title)),
  source      TEXT NOT NULL,                    -- where our copy was typed from (public domain)
  checked_by  TEXT,                             -- who verified the text (R-LIB-2)
  status      TEXT NOT NULL DEFAULT 'draft' CHECK (status IN ('draft', 'published')),
  sort_order  INTEGER NOT NULL DEFAULT 0,
  updated_at  INTEGER NOT NULL
);

CREATE TABLE chapters (
  id          TEXT PRIMARY KEY,                 -- e.g. 'bhagavad-gita.02'
  book_id     TEXT NOT NULL REFERENCES books (id),
  n           INTEGER NOT NULL,
  title       TEXT NOT NULL CHECK (json_valid(title)),
  UNIQUE (book_id, n)
);

CREATE TABLE verses (
  id          TEXT PRIMARY KEY,                 -- permanent id, e.g. 'bhagavad-gita.02.047' (needed for R2 Sahayak)
  book_id     TEXT NOT NULL REFERENCES books (id),
  chapter_id  TEXT REFERENCES chapters (id),
  n           INTEGER NOT NULL,
  kind        TEXT NOT NULL DEFAULT 'verse' CHECK (kind IN ('verse', 'doha', 'chaupai', 'shloka', 'sortha', 'prose')),
  original    TEXT NOT NULL,                    -- Devanagari original
  roman       TEXT,                             -- Roman transliteration, used for search
  meaning     TEXT CHECK (meaning IS NULL OR json_valid(meaning))  -- R2
);
CREATE INDEX idx_verses_book ON verses (book_id, chapter_id, n);

-- Full-text search across original and Roman text (Devanagari or Roman queries)
CREATE VIRTUAL TABLE verses_fts USING fts5 (original, roman, content = 'verses', content_rowid = 'rowid');
CREATE TRIGGER verses_ai AFTER INSERT ON verses BEGIN
  INSERT INTO verses_fts (rowid, original, roman) VALUES (new.rowid, new.original, new.roman);
END;
CREATE TRIGGER verses_ad AFTER DELETE ON verses BEGIN
  INSERT INTO verses_fts (verses_fts, rowid, original, roman) VALUES ('delete', old.rowid, old.original, old.roman);
END;
CREATE TRIGGER verses_au AFTER UPDATE ON verses BEGIN
  INSERT INTO verses_fts (verses_fts, rowid, original, roman) VALUES ('delete', old.rowid, old.original, old.roman);
  INSERT INTO verses_fts (rowid, original, roman) VALUES (new.rowid, new.original, new.roman);
END;

CREATE TABLE festivals (
  id          TEXT PRIMARY KEY,                 -- e.g. 'kojagara'
  name        TEXT NOT NULL CHECK (json_valid(name)),
  rule        TEXT NOT NULL CHECK (json_valid(rule)),        -- how the date is found (tithi, month, paksha…)
  about       TEXT NOT NULL DEFAULT '{}' CHECK (json_valid(about)),
  mithila     INTEGER NOT NULL DEFAULT 1 CHECK (mithila IN (0, 1)),
  service_id  TEXT,                             -- related puja to book
  checked_by  TEXT,
  updated_at  INTEGER NOT NULL
);

CREATE TABLE services (
  id            TEXT PRIMARY KEY,               -- e.g. 'satyanarayan-katha'
  kind          TEXT NOT NULL DEFAULT 'home_puja' CHECK (kind IN ('home_puja', 'brahman_bhoj')),
  name          TEXT NOT NULL CHECK (json_valid(name)),
  duration_min  INTEGER NOT NULL CHECK (duration_min > 0),
  -- Large = usually more than 3 hours (PRD R-SIZE-1); Brahman Bhoj is always large
  size          TEXT GENERATED ALWAYS AS (CASE WHEN kind = 'brahman_bhoj' OR duration_min > 180 THEN 'large' ELSE 'small' END) STORED,
  kit_items     TEXT NOT NULL DEFAULT '[]' CHECK (json_valid(kit_items)),
  active        INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
  sort_order    INTEGER NOT NULL DEFAULT 0,
  updated_at    INTEGER NOT NULL
);

CREATE TABLE prices (
  service_id      TEXT NOT NULL REFERENCES services (id),
  city_tier       TEXT NOT NULL CHECK (city_tier IN ('delhi_ncr', 'patna', 'bihar_other')),
  dakshina_paise  INTEGER NOT NULL CHECK (dakshina_paise > 0),   -- per Brahman for Brahman Bhoj
  margin_paise    INTEGER NOT NULL CHECK (margin_paise >= 0),     -- ₹500 small, up to ₹1,000 large (R-MARGIN-1)
  kit_paise       INTEGER NOT NULL DEFAULT 0 CHECK (kit_paise >= 0),
  updated_at      INTEGER NOT NULL,
  PRIMARY KEY (service_id, city_tier)
);

CREATE TABLE card_templates (
  id          TEXT PRIMARY KEY,
  occasion    TEXT NOT NULL CHECK (json_valid(occasion)),
  image_url   TEXT NOT NULL,                    -- served from Cloudflare Pages
  layout      TEXT NOT NULL DEFAULT '{}' CHECK (json_valid(layout)),
  active      INTEGER NOT NULL DEFAULT 1 CHECK (active IN (0, 1)),
  updated_at  INTEGER NOT NULL
);

CREATE TABLE faqs (
  id          TEXT PRIMARY KEY,
  question    TEXT NOT NULL CHECK (json_valid(question)),
  answer      TEXT NOT NULL CHECK (json_valid(answer)),
  sort_order  INTEGER NOT NULL DEFAULT 0,
  updated_at  INTEGER NOT NULL
);
