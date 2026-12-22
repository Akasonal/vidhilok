import { Hono } from 'hono';

type Bindings = { DB_CONTENT: D1Database };

/** Sacred texts (PRD F5). Public and read-only: published books only. */
export const library = new Hono<{ Bindings: Bindings }>();

const parse = (v: unknown) => (typeof v === 'string' ? JSON.parse(v) : null);

/** Book list with how many verses each has. collection: 'general' or 'mithila' (shown to everyone, any language). */
library.get('/v1/books', async (c) => {
  const { results } = await c.env.DB_CONTENT.prepare(
    `SELECT b.id, b.title, b.collection, b.updated_at,
            (SELECT count(*) FROM verses v WHERE v.book_id = b.id) AS verses
       FROM books b WHERE b.status = 'published'
      ORDER BY b.sort_order, b.id`,
  ).all();
  c.header('Cache-Control', 'public, max-age=3600');
  return c.json({ books: results.map((r) => ({ ...r, title: parse(r.title) })) });
});

/** One whole book: details, about text, chapters and verses (small enough to send at once and keep offline). */
library.get('/v1/books/:id', async (c) => {
  const id = c.req.param('id');
  const db = c.env.DB_CONTENT;
  const book = await db
    .prepare(`SELECT id, title, collection, about, credit, source, checked_by, updated_at FROM books WHERE id = ? AND status = 'published'`)
    .bind(id)
    .first();
  if (!book) return c.json({ error: 'not_found' }, 404);
  const [chapters, verses] = await db.batch([
    db.prepare('SELECT id, n, title FROM chapters WHERE book_id = ? ORDER BY n').bind(id),
    db.prepare('SELECT id, chapter_id, n, kind, original, meaning FROM verses WHERE book_id = ? ORDER BY chapter_id, n').bind(id),
  ]);
  const byChapter = new Map<string, unknown[]>();
  for (const v of (verses?.results ?? []) as { chapter_id: string; meaning: string | null }[]) {
    const { chapter_id, meaning, ...rest } = v;
    const verse = meaning ? { ...rest, meaning: parse(meaning) } : rest; // {hi, mai, en}; left out when there is none
    byChapter.set(chapter_id, [...(byChapter.get(chapter_id) ?? []), verse]);
  }
  c.header('Cache-Control', 'public, max-age=3600');
  return c.json({
    book: { ...book, title: parse(book.title), about: parse(book.about), credit: parse(book.credit) },
    chapters: ((chapters?.results ?? []) as { id: string; n: number; title: string }[]).map((ch) => ({
      ...ch,
      title: parse(ch.title),
      verses: byChapter.get(ch.id) ?? [],
    })),
  });
});
