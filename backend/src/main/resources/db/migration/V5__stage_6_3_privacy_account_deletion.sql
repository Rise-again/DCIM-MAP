alter table users
    add column if not exists phone_hash varchar(128),
    add column if not exists deletion_status varchar(32) not null default 'active',
    add column if not exists deleted_at timestamptz,
    add column if not exists deleted_reason varchar(280);

update users
set phone_hash = encode(digest(phone, 'sha256'), 'hex')
where phone is not null and phone_hash is null;

alter table users drop constraint if exists users_phone_key;

create unique index if not exists idx_users_active_phone_hash_unique
    on users(phone_hash)
    where phone_hash is not null and deletion_status <> 'deleted';

create index if not exists idx_users_deletion_status
    on users(deletion_status, deleted_at);

alter table user_profiles
    add column if not exists deleted_at timestamptz;

alter table oauth_accounts
    add column if not exists deleted_at timestamptz;

alter table post_images
    add column if not exists deleted_at timestamptz;

create table if not exists user_data_cleanup_tasks (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null,
    object_url text not null,
    object_kind varchar(32) not null,
    status varchar(32) not null default 'pending',
    created_at timestamptz not null default now(),
    processed_at timestamptz,
    error_message text
);

create index if not exists idx_user_data_cleanup_tasks_status
    on user_data_cleanup_tasks(status, created_at);
