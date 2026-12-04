-- Esquema inicial. Las tablas de eventos y fotos llegan en la fase 1.
create table app_info (
    key   text primary key,
    value text not null
);

insert into app_info (key, value) values ('schema', 'moments');
