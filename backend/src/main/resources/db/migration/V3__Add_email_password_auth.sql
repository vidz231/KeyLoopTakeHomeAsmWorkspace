alter table app_users
    add column password_hash varchar(255);

update app_users
set password_hash = '$2y$10$zN3JxxgOYcfH.xm6PSSzteWquwX6NlIGEfJ2yrS9jNfFJdwnlGwmW';

alter table app_users
    alter column password_hash set not null;

create unique index ux_app_users_email
    on app_users (lower(email));
