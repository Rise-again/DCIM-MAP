create extension if not exists pgcrypto;

create table if not exists users (
    id uuid primary key default gen_random_uuid(),
    phone varchar(20) unique,
    status varchar(24) not null default 'active',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists user_profiles (
    user_id uuid primary key references users(id) on delete cascade,
    nickname varchar(64),
    avatar_url text,
    bio varchar(280),
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create table if not exists phone_verification_codes (
    id uuid primary key default gen_random_uuid(),
    phone varchar(20) not null,
    code_hash varchar(128) not null,
    purpose varchar(32) not null default 'login',
    expires_at timestamptz not null,
    consumed_at timestamptz,
    created_at timestamptz not null default now()
);

create index if not exists idx_phone_codes_phone_created_at
    on phone_verification_codes(phone, created_at desc);

create table if not exists oauth_accounts (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references users(id) on delete cascade,
    provider varchar(24) not null,
    provider_open_id varchar(128) not null,
    union_id varchar(128),
    created_at timestamptz not null default now(),
    unique(provider, provider_open_id)
);

create index if not exists idx_oauth_accounts_user_id
    on oauth_accounts(user_id);

create table if not exists user_sessions (
    id uuid primary key default gen_random_uuid(),
    user_id uuid not null references users(id) on delete cascade,
    refresh_token_hash varchar(128) not null,
    device_name varchar(120),
    revoked_at timestamptz,
    expires_at timestamptz not null,
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now()
);

create index if not exists idx_user_sessions_user_id
    on user_sessions(user_id);

create index if not exists idx_user_sessions_refresh_token_hash
    on user_sessions(refresh_token_hash);
