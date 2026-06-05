create table notifications (
    id uuid primary key,
    recipient_user_id uuid not null references app_users(id) on delete cascade,
    lead_id uuid not null references leads(id) on delete cascade,
    actor_user_id uuid not null references app_users(id),
    type varchar(80) not null,
    payload jsonb not null,
    created_at timestamptz not null,
    read_at timestamptz,
    expires_at timestamptz
);

create index ix_notifications_recipient_read_created
    on notifications (recipient_user_id, read_at, created_at desc);

create index ix_notifications_expires_at
    on notifications (expires_at)
    where expires_at is not null;
