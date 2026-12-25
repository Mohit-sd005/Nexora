create table nexora.organizations (
    id         uuid        primary key default gen_random_uuid(),
    name       text        not null,
    slug       text        not null,
    status     text        not null default 'ACTIVE',
    created_at timestamptz not null default now(),
    updated_at timestamptz not null default now(),

    constraint organizations_slug_unique unique (slug),
    constraint organizations_status_valid check (status in ('ACTIVE', 'SUSPENDED'))
);
