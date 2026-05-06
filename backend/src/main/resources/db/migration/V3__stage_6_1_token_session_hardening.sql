alter table user_sessions
    add column if not exists last_refreshed_at timestamptz,
    add column if not exists reuse_detected_at timestamptz;

create table if not exists refresh_token_history (
    token_hash varchar(128) primary key,
    session_id uuid not null references user_sessions(id) on delete cascade,
    user_id uuid not null references users(id) on delete cascade,
    status varchar(24) not null check (status in ('active', 'rotated', 'revoked')),
    created_at timestamptz not null default now(),
    rotated_at timestamptz,
    revoked_at timestamptz,
    reused_at timestamptz
);

create index if not exists idx_refresh_token_history_session_id
    on refresh_token_history(session_id);

create index if not exists idx_refresh_token_history_user_id
    on refresh_token_history(user_id);

create index if not exists idx_refresh_token_history_status
    on refresh_token_history(status);

insert into refresh_token_history(token_hash, session_id, user_id, status, created_at)
select refresh_token_hash, id, user_id, 'active', created_at
from user_sessions
where revoked_at is null
on conflict(token_hash) do nothing;

create unique index if not exists idx_oauth_accounts_provider_open_id_unique
    on oauth_accounts(provider, provider_open_id);

create unique index if not exists idx_oauth_accounts_provider_union_id_unique
    on oauth_accounts(provider, union_id)
    where union_id is not null;
