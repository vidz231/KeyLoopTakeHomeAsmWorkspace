create table dealerships (
    id uuid primary key,
    code varchar(50) not null unique,
    name varchar(160) not null,
    timezone varchar(80) not null,
    created_at timestamptz not null,
    updated_at timestamptz not null
);

create table app_users (
    id uuid primary key,
    dealership_id uuid not null references dealerships(id),
    email varchar(320) not null,
    display_name varchar(160) not null,
    role varchar(40) not null,
    active boolean not null,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    constraint app_users_role_check check (role in ('WEBSITE_INTEGRATION', 'SALES', 'MANAGER', 'ADMIN'))
);

create unique index ux_app_users_dealership_email
    on app_users (dealership_id, lower(email));

create table customers (
    id uuid primary key,
    dealership_id uuid not null references dealerships(id),
    first_name varchar(120) not null,
    last_name varchar(120) not null,
    email varchar(320),
    phone varchar(40),
    created_at timestamptz not null,
    updated_at timestamptz not null
);

create index ix_customers_dealership_email
    on customers (dealership_id, lower(email))
    where email is not null;

create index ix_customers_dealership_phone
    on customers (dealership_id, phone)
    where phone is not null;

create table vehicles (
    id uuid primary key,
    dealership_id uuid not null references dealerships(id),
    vin varchar(17),
    make varchar(80) not null,
    model varchar(80) not null,
    model_year integer,
    registration_number varchar(40),
    created_at timestamptz not null,
    updated_at timestamptz not null
);

create unique index ux_vehicles_dealership_vin
    on vehicles (dealership_id, upper(vin))
    where vin is not null;

create index ix_vehicles_dealership_registration
    on vehicles (dealership_id, registration_number)
    where registration_number is not null;

create table lead_sources (
    id uuid primary key,
    code varchar(50) not null unique,
    name varchar(120) not null,
    channel varchar(40) not null,
    active boolean not null,
    constraint lead_sources_channel_check check (channel in ('WEBSITE', 'PHONE', 'EMAIL', 'THIRD_PARTY'))
);

create table campaigns (
    id uuid primary key,
    dealership_id uuid not null references dealerships(id),
    name varchar(160) not null,
    status varchar(40) not null,
    starts_at timestamptz,
    ends_at timestamptz,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    constraint campaigns_status_check check (status in ('DRAFT', 'ACTIVE', 'PAUSED', 'ENDED'))
);

create index ix_campaigns_dealership_status
    on campaigns (dealership_id, status);

create table leads (
    id uuid primary key,
    dealership_id uuid not null references dealerships(id),
    customer_id uuid not null references customers(id),
    vehicle_id uuid not null references vehicles(id),
    source_id uuid not null references lead_sources(id),
    campaign_id uuid references campaigns(id),
    status varchar(40) not null,
    priority varchar(40) not null,
    inquiry_message varchar(2000),
    received_at timestamptz not null,
    created_at timestamptz not null,
    updated_at timestamptz not null,
    constraint leads_status_check check (status in ('NEW', 'CONTACTED', 'QUALIFIED', 'APPOINTMENT_SET', 'CLOSED_WON', 'CLOSED_LOST')),
    constraint leads_priority_check check (priority in ('LOW', 'NORMAL', 'HIGH', 'URGENT'))
);

create index ix_leads_dealership_status_received
    on leads (dealership_id, status, received_at desc);

create index ix_leads_source
    on leads (source_id);

create index ix_leads_campaign
    on leads (campaign_id)
    where campaign_id is not null;

create table lead_assignments (
    id uuid primary key,
    lead_id uuid not null references leads(id) on delete cascade,
    assigned_to_user_id uuid not null references app_users(id),
    assigned_by_user_id uuid not null references app_users(id),
    assigned_at timestamptz not null,
    ended_at timestamptz
);

create unique index ux_lead_assignments_active
    on lead_assignments (lead_id)
    where ended_at is null;

create index ix_lead_assignments_assigned_to_active
    on lead_assignments (assigned_to_user_id, lead_id)
    where ended_at is null;

create table lead_activities (
    id uuid primary key,
    lead_id uuid not null references leads(id) on delete cascade,
    actor_user_id uuid not null references app_users(id),
    type varchar(40) not null,
    summary varchar(220) not null,
    notes varchar(2000),
    occurred_at timestamptz not null,
    next_follow_up_at timestamptz,
    created_at timestamptz not null,
    constraint lead_activities_type_check check (type in ('CALL', 'EMAIL', 'SMS', 'NOTE', 'MEETING'))
);

create index ix_lead_activities_lead_timeline
    on lead_activities (lead_id, occurred_at, created_at);
