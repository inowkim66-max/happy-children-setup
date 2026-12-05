-- Happy Children QuizBook cloud schema v1 (additive; keeps existing rows/UI intact)
-- API access: authenticated owner only for quiz book contents (which include answers).
-- Private image bucket: members may read; family owner may upload/update/delete.
-- Storage paths: <family_uuid>/<book_uuid>/images/<safe-image-name>.{jpg,png,webp}
-- The Android V1.3.7 ZIP currently uses LOCAL bookshelf storage; this migration does not enable sync by itself.

create table if not exists public.quiz_books (
  id uuid primary key default gen_random_uuid(),
  family_id uuid not null references public.families(id) on delete cascade,
  created_by uuid not null default auth.uid(),
  title text not null check (char_length(title) between 1 and 200),
  subject text not null default '',
  grade text not null default '',
  format_version integer not null default 1 check (format_version >= 1),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique (family_id, id)
);

create table if not exists public.quiz_book_chapters (
  id uuid primary key default gen_random_uuid(),
  family_id uuid not null,
  book_id uuid not null,
  title text not null check (char_length(title) between 1 and 200),
  sort_order integer not null default 0 check (sort_order >= 0),
  created_at timestamptz not null default now(),
  unique (family_id, id),
  constraint hc_qbc_book_fk foreign key (family_id, book_id)
    references public.quiz_books(family_id, id) on delete cascade
);

create table if not exists public.quiz_book_items (
  id uuid primary key default gen_random_uuid(),
  family_id uuid not null,
  chapter_id uuid not null,
  sort_order integer not null default 0 check (sort_order >= 0),
  question_json jsonb not null check (jsonb_typeof(question_json) = 'object'),
  image_path text,
  needs_review boolean not null default false,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  constraint hc_qbi_chapter_fk foreign key (family_id, chapter_id)
    references public.quiz_book_chapters(family_id, id) on delete cascade
);

-- Existing quiz questions remain unchanged unless a client explicitly supplies a path.
alter table public.quiz_questions add column if not exists image_path text;

create index if not exists hc_qb_family_created on public.quiz_books(family_id, created_at desc);
create index if not exists hc_qbc_family_book_order on public.quiz_book_chapters(family_id, book_id, sort_order);
create index if not exists hc_qbi_family_chapter_order on public.quiz_book_items(family_id, chapter_id, sort_order);

alter table public.quiz_books enable row level security;
alter table public.quiz_book_chapters enable row level security;
alter table public.quiz_book_items enable row level security;

-- Parent-only access. Child devices must receive assigned quizzes via existing quiz transport.
create policy hc_qb_owner_select on public.quiz_books
  for select to authenticated using (public.is_family_owner(family_id));
create policy hc_qb_owner_insert on public.quiz_books
  for insert to authenticated with check (public.is_family_owner(family_id) and created_by = (select auth.uid()));
create policy hc_qb_owner_update on public.quiz_books
  for update to authenticated using (public.is_family_owner(family_id))
  with check (public.is_family_owner(family_id) and created_by = (select auth.uid()));
create policy hc_qb_owner_delete on public.quiz_books
  for delete to authenticated using (public.is_family_owner(family_id));

create policy hc_qbc_owner_select on public.quiz_book_chapters
  for select to authenticated using (public.is_family_owner(family_id));
create policy hc_qbc_owner_insert on public.quiz_book_chapters
  for insert to authenticated with check (public.is_family_owner(family_id));
create policy hc_qbc_owner_update on public.quiz_book_chapters
  for update to authenticated using (public.is_family_owner(family_id))
  with check (public.is_family_owner(family_id));
create policy hc_qbc_owner_delete on public.quiz_book_chapters
  for delete to authenticated using (public.is_family_owner(family_id));

create policy hc_qbi_owner_select on public.quiz_book_items
  for select to authenticated using (public.is_family_owner(family_id));
create policy hc_qbi_owner_insert on public.quiz_book_items
  for insert to authenticated with check (public.is_family_owner(family_id));
create policy hc_qbi_owner_update on public.quiz_book_items
  for update to authenticated using (public.is_family_owner(family_id))
  with check (public.is_family_owner(family_id));
create policy hc_qbi_owner_delete on public.quiz_book_items
  for delete to authenticated using (public.is_family_owner(family_id));

grant select, insert, update, delete on
  public.quiz_books, public.quiz_book_chapters, public.quiz_book_items to authenticated;

insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values (
  'hc-quiz-images', 'hc-quiz-images', false, 5242880,
  array['image/jpeg','image/png','image/webp']
)
on conflict (id) do nothing;

-- Private photos can be displayed by existing family members if the photo path belongs to that family.
create policy hc_quiz_images_member_read on storage.objects
  for select to authenticated using (
    bucket_id = 'hc-quiz-images' and exists (
      select 1 from public.families f
      where f.id::text = (storage.foldername(name))[1]
        and public.is_family_member(f.id)
    )
  );

-- Only an owning parent can upload into an existing book's family/book directory.
create policy hc_quiz_images_owner_insert on storage.objects
  for insert to authenticated with check (
    bucket_id = 'hc-quiz-images' and exists (
      select 1 from public.quiz_books b
      where b.family_id::text = (storage.foldername(name))[1]
        and b.id::text = (storage.foldername(name))[2]
        and (storage.foldername(name))[3] = 'images'
        and public.is_family_owner(b.family_id)
    )
  );

create policy hc_quiz_images_owner_update on storage.objects
  for update to authenticated using (
    bucket_id = 'hc-quiz-images' and exists (
      select 1 from public.quiz_books b
      where b.family_id::text = (storage.foldername(name))[1]
        and b.id::text = (storage.foldername(name))[2]
        and (storage.foldername(name))[3] = 'images'
        and public.is_family_owner(b.family_id)
    )
  ) with check (
    bucket_id = 'hc-quiz-images' and exists (
      select 1 from public.quiz_books b
      where b.family_id::text = (storage.foldername(name))[1]
        and b.id::text = (storage.foldername(name))[2]
        and (storage.foldername(name))[3] = 'images'
        and public.is_family_owner(b.family_id)
    )
  );

create policy hc_quiz_images_owner_delete on storage.objects
  for delete to authenticated using (
    bucket_id = 'hc-quiz-images' and exists (
      select 1 from public.quiz_books b
      where b.family_id::text = (storage.foldername(name))[1]
        and b.id::text = (storage.foldername(name))[2]
        and (storage.foldername(name))[3] = 'images'
        and public.is_family_owner(b.family_id)
    )
  );
