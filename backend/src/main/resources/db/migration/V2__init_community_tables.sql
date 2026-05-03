create table if not exists posts (
    id uuid primary key default gen_random_uuid(),
    author_id uuid not null references users(id) on delete cascade,
    content varchar(2000) not null,
    visibility varchar(24) not null default 'public',
    latitude double precision,
    longitude double precision,
    like_count integer not null default 0,
    comment_count integer not null default 0,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz
);

create index if not exists idx_posts_created_at
    on posts(created_at desc)
    where deleted_at is null;

create index if not exists idx_posts_author_id
    on posts(author_id);

create table if not exists post_images (
    id uuid primary key default gen_random_uuid(),
    post_id uuid not null references posts(id) on delete cascade,
    url text not null,
    width integer,
    height integer,
    sort_order integer not null default 0,
    created_at timestamptz not null default now()
);

create index if not exists idx_post_images_post_id
    on post_images(post_id, sort_order);

create table if not exists comments (
    id uuid primary key default gen_random_uuid(),
    post_id uuid not null references posts(id) on delete cascade,
    author_id uuid not null references users(id) on delete cascade,
    parent_id uuid references comments(id) on delete cascade,
    content varchar(1000) not null,
    like_count integer not null default 0,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),
    deleted_at timestamptz
);

create index if not exists idx_comments_post_id_created_at
    on comments(post_id, created_at asc)
    where deleted_at is null;

create index if not exists idx_comments_author_id
    on comments(author_id);

create table if not exists likes (
    id uuid primary key default gen_random_uuid(),
    target_type varchar(24) not null,
    target_id uuid not null,
    user_id uuid not null references users(id) on delete cascade,
    created_at timestamptz not null default now(),
    unique(target_type, target_id, user_id)
);

create index if not exists idx_likes_user_id
    on likes(user_id);

create table if not exists content_reports (
    id uuid primary key default gen_random_uuid(),
    target_type varchar(24) not null,
    target_id uuid not null,
    reporter_id uuid not null references users(id) on delete cascade,
    reason varchar(240) not null,
    status varchar(24) not null default 'pending',
    created_at timestamptz not null default now(),
    unique(target_type, target_id, reporter_id)
);

create index if not exists idx_content_reports_status_created_at
    on content_reports(status, created_at desc);
