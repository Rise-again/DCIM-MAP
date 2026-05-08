alter table posts
    add column if not exists review_status varchar(24) not null default 'approved',
    add column if not exists reviewed_at timestamptz,
    add column if not exists rejected_at timestamptz,
    add column if not exists review_reason varchar(280);

alter table comments
    add column if not exists review_status varchar(24) not null default 'approved',
    add column if not exists reviewed_at timestamptz,
    add column if not exists rejected_at timestamptz,
    add column if not exists review_reason varchar(280);

alter table post_images
    add column if not exists object_name text,
    add column if not exists bucket varchar(128),
    add column if not exists content_type varchar(128),
    add column if not exists size_bytes bigint;

alter table content_reports
    add column if not exists resolved_at timestamptz,
    add column if not exists resolved_by uuid,
    add column if not exists resolution_note varchar(280);

create table if not exists media_cleanup_tasks (
    id uuid primary key default gen_random_uuid(),
    user_id uuid,
    object_url text not null,
    object_name text,
    bucket varchar(128),
    object_kind varchar(32) not null,
    source_table varchar(64),
    source_id uuid,
    status varchar(32) not null default 'pending',
    created_at timestamptz not null default now(),
    processed_at timestamptz,
    error_message text
);

create index if not exists idx_posts_review_public_created
    on posts(review_status, created_at desc, id desc)
    where deleted_at is null and visibility = 'public';

create index if not exists idx_comments_review_post_created
    on comments(review_status, post_id, created_at asc, id asc)
    where deleted_at is null;

create index if not exists idx_content_reports_status_resolved
    on content_reports(status, resolved_at, created_at desc);

create index if not exists idx_media_cleanup_tasks_status
    on media_cleanup_tasks(status, created_at);
