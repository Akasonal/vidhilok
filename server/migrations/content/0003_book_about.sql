-- Books get an "about" text per language: history, why people read it, how to read, questions and answers.
-- Simple format: lines starting "## " are headings, "### " are questions, "- " are points, others are paragraphs.
ALTER TABLE books ADD COLUMN about TEXT CHECK (about IS NULL OR json_valid(about));
