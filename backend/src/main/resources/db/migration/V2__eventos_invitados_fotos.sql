create table organizers (
    id            uuid primary key,
    email         text not null unique,
    password_hash text not null,
    name          text not null,
    created_at    timestamptz not null default now()
);

create table events (
    id           uuid primary key,
    organizer_id uuid not null references organizers (id),
    slug         text not null unique,
    name         text not null,
    starts_at    timestamptz,
    ends_at      timestamptz,
    moderation   text not null default 'post' check (moderation in ('pre', 'post')),
    created_at   timestamptz not null default now()
);

create table albums (
    id       uuid primary key,
    event_id uuid not null references events (id) on delete cascade,
    name     text not null,
    position int  not null default 0
);
create index albums_event on albums (event_id, position);

create table challenges (
    id          uuid primary key,
    event_id    uuid not null references events (id) on delete cascade,
    title       text not null,
    description text,
    active      boolean not null default true,
    position    int not null default 0
);
create index challenges_event on challenges (event_id, position);

create table guests (
    id           uuid primary key,
    event_id     uuid not null references events (id) on delete cascade,
    display_name text not null,
    token_hash   text not null unique,
    created_at   timestamptz not null default now()
);
create index guests_event on guests (event_id);

create table photos (
    id            uuid primary key,
    event_id      uuid not null references events (id) on delete cascade,
    guest_id      uuid not null references guests (id) on delete cascade,
    album_id      uuid references albums (id) on delete set null,
    challenge_id  uuid references challenges (id) on delete set null,
    status        text not null check (status in ('processing', 'pending', 'approved', 'hidden', 'failed')),
    content_type  text not null,
    size_bytes    bigint not null,
    original_path text not null,
    width         int,
    height        int,
    taken_at      timestamptz,
    created_at    timestamptz not null default now()
);
create index photos_event_created on photos (event_id, created_at desc);
create index photos_guest on photos (guest_id, created_at desc);
