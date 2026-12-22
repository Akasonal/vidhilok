-- Publish the four draft books so the app shows them (Akhil, 23 Dec 2026), before their text and
-- meanings have been checked. checked_by stays as it was, so it still shows they await checking.
UPDATE books SET status = 'published', updated_at = 1798050000000
 WHERE id IN ('durga-saptashati', 'sundarkand', 'vishnu-sahasranama', 'satyanarayan-katha')
   AND status = 'draft';
