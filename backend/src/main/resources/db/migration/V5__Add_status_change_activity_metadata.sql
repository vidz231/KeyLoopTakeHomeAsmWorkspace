alter table lead_activities
    add column previous_status varchar(40),
    add column new_status varchar(40);

alter table lead_activities
    drop constraint lead_activities_type_check;

alter table lead_activities
    add constraint lead_activities_type_check
        check (type in ('CALL', 'EMAIL', 'SMS', 'NOTE', 'MEETING', 'STATUS_CHANGE'));

alter table lead_activities
    add constraint lead_activities_previous_status_check
        check (previous_status is null or previous_status in ('NEW', 'CONTACTED', 'QUALIFIED', 'APPOINTMENT_SET', 'CLOSED_WON', 'CLOSED_LOST'));

alter table lead_activities
    add constraint lead_activities_new_status_check
        check (new_status is null or new_status in ('NEW', 'CONTACTED', 'QUALIFIED', 'APPOINTMENT_SET', 'CLOSED_WON', 'CLOSED_LOST'));
