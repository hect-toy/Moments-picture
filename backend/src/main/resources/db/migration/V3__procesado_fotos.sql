alter table photos
    add column display_path text,
    add column thumb_path   text,
    add column attempts     int not null default 0,
    add column processed_at timestamptz,
    add column last_error   text;

-- La cola de procesado son las fotos en estado 'processing'.
create index photos_processing on photos (created_at) where status = 'processing';
-- Galería: fotos aprobadas de un evento, de la más nueva a la más vieja.
create index photos_event_status_created on photos (event_id, status, created_at desc, id desc);
