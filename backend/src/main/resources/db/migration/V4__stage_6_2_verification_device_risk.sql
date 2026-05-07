alter table phone_verification_codes
    add column if not exists device_id varchar(128),
    add column if not exists ip_address varchar(64),
    add column if not exists user_id uuid references users(id) on delete set null;

create index if not exists idx_phone_codes_device_created_at
    on phone_verification_codes(device_id, created_at desc)
    where device_id is not null;

create index if not exists idx_phone_codes_ip_created_at
    on phone_verification_codes(ip_address, created_at desc)
    where ip_address is not null;

create index if not exists idx_phone_codes_user_id
    on phone_verification_codes(user_id)
    where user_id is not null;

alter table user_sessions
    add column if not exists device_id varchar(128);

create index if not exists idx_user_sessions_device_id
    on user_sessions(device_id)
    where device_id is not null;
