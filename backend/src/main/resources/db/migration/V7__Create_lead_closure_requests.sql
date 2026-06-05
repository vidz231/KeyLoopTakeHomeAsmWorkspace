create table lead_closure_requests (
    id uuid primary key,
    lead_id uuid not null references leads(id) on delete cascade,
    requested_status varchar(40) not null,
    reason varchar(2000) not null,
    requested_by_user_id uuid not null references app_users(id),
    status varchar(40) not null,
    reviewed_by_user_id uuid references app_users(id),
    reviewed_at timestamptz,
    reviewer_note varchar(2000),
    created_at timestamptz not null,
    updated_at timestamptz not null,
    constraint lead_closure_requests_requested_status_check
        check (requested_status in ('CLOSED_WON', 'CLOSED_LOST')),
    constraint lead_closure_requests_status_check
        check (status in ('PENDING', 'APPROVED', 'REJECTED')),
    constraint lead_closure_requests_reason_check
        check (length(trim(reason)) > 0),
    constraint lead_closure_requests_review_check
        check (
            (status = 'PENDING' and reviewed_by_user_id is null and reviewed_at is null)
            or
            (status in ('APPROVED', 'REJECTED') and reviewed_by_user_id is not null and reviewed_at is not null)
        )
);

create unique index ux_lead_closure_requests_pending_lead
    on lead_closure_requests (lead_id)
    where status = 'PENDING';

create index ix_lead_closure_requests_status_created
    on lead_closure_requests (status, created_at);

create index ix_lead_closure_requests_lead_status
    on lead_closure_requests (lead_id, status);
