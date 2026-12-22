-- Library sections: 'general' books, and 'mithila' (Vidhilok's own Mithila collection, shown to every user in any language).
ALTER TABLE books ADD COLUMN collection TEXT NOT NULL DEFAULT 'general' CHECK (collection IN ('general', 'mithila'));
-- Credit shown to readers (translator / publisher acknowledgement), JSON per language like title: {"mai": "...", "hi": "...", "en": "..."}.
ALTER TABLE books ADD COLUMN credit TEXT CHECK (credit IS NULL OR json_valid(credit));
