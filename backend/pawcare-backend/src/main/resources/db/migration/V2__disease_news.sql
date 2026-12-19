-- Automatically collected news reports about animal disease in India. Always shown as "not verified".
create table disease_news (
    id            uuid primary key,
    source        varchar(20)   not null,
    title         varchar(500)  not null,
    url           varchar(1000) not null unique,
    publisher     varchar(200),
    published_at  timestamptz   not null,
    disease       varchar(120)  not null,
    species       text[]        not null default '{}',
    state         varchar(80)   not null,
    title_key     varchar(300)  not null unique,
    status        varchar(20)   not null default 'NEW',
    alert_id      uuid references disease_alerts (id) on delete set null,
    notified      boolean       not null default false,
    created_at    timestamptz   not null,
    updated_at    timestamptz   not null
);
create index ix_disease_news_published on disease_news (published_at desc);
create index ix_disease_news_state on disease_news (state, disease);
