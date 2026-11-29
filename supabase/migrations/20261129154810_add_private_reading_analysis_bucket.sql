insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values ('hc-reading-audio', 'hc-reading-audio', false, 10485760,
  array['audio/wav','audio/x-wav','audio/mp4','audio/m4a','audio/aac'])
on conflict (id) do update set public = false,
  file_size_limit = excluded.file_size_limit, allowed_mime_types = excluded.allowed_mime_types;
