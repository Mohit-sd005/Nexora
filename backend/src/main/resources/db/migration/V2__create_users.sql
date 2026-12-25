-- Supabase Auth owns sign-in. Nexora never stores passwords.
create table nexora.users (
    id               uuid        primary key default gen_random_uuid(),
    supabase_user_id uuid        not null,
    email            text        not null,
    display_name     text,
    created_at       timestamptz not null default now(),

    constraint users_supabase_user_id_unique unique (supabase_user_id)
);
