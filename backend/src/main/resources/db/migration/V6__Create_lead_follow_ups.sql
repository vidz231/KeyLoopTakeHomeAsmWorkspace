create extension if not exists pgcrypto;

create table lead_follow_ups (
    id uuid primary key,
    lead_id uuid not null references leads(id) on delete cascade,
    created_from_activity_id uuid references lead_activities(id) on delete set null,
    completion_activity_id uuid references lead_activities(id) on delete set null,
    due_at timestamptz not null,
    status varchar(40) not null,
    completed_by_user_id uuid references app_users(id),
    completed_at timestamptz,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    constraint lead_follow_ups_status_check check (status in ('OPEN', 'COMPLETED')),
    constraint lead_follow_ups_completion_check check (
        (status = 'OPEN' and completed_at is null and completed_by_user_id is null and completion_activity_id is null)
        or
        (status = 'COMPLETED' and completed_at is not null and completed_by_user_id is not null and completion_activity_id is not null)
    )
);

create index ix_lead_follow_ups_open_due
    on lead_follow_ups (status, due_at)
    where status = 'OPEN';

create index ix_lead_follow_ups_lead_status_due
    on lead_follow_ups (lead_id, status, due_at);

insert into lead_follow_ups (
    id,
    lead_id,
    created_from_activity_id,
    due_at,
    status,
    created_at,
    updated_at
)
select gen_random_uuid(),
       activity.lead_id,
       activity.id,
       activity.next_follow_up_at,
       'OPEN',
       activity.created_at,
       activity.created_at
from lead_activities activity
where activity.next_follow_up_at is not null;
