-- Additive hardening: default grants may expose new public tables to anon.
-- Keep the RLS policies from the main quizbook migration, while minimizing SQL privileges.
revoke all privileges on table
  public.quiz_books,
  public.quiz_book_chapters,
  public.quiz_book_items
from public, anon, authenticated;

grant select, insert, update, delete on table
  public.quiz_books,
  public.quiz_book_chapters,
  public.quiz_book_items
to authenticated;

-- Table ownership/permissions for postgres and service_role remain unchanged.
