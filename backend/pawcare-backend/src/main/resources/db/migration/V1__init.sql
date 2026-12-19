-- PawCare initial schema. One PostgreSQL database; each module owns its tables.
-- Cross-module references are plain UUID foreign keys (no JPA relationships across modules).

create extension if not exists btree_gist;

-- ============ IDENTITY ============
create table users (
    id              uuid primary key,
    full_name       varchar(120) not null,
    email           varchar(160) not null unique,
    phone           varchar(30),
    password_hash   varchar(100) not null,
    city            varchar(80),
    state           varchar(80),
    country         varchar(80),
    photo_url       varchar(500),
    active          boolean      not null default true,
    email_verified  boolean      not null default false,
    alerts_opt_in   boolean      not null default true,
    last_login_at   timestamptz,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null
);

create table user_roles (
    user_id uuid        not null references users (id) on delete cascade,
    role    varchar(40) not null,
    primary key (user_id, role)
);

create table refresh_tokens (
    id          uuid primary key,
    user_id     uuid         not null references users (id) on delete cascade,
    token_hash  varchar(100) not null unique,
    expires_at  timestamptz  not null,
    revoked     boolean      not null default false,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null
);
create index ix_refresh_user on refresh_tokens (user_id);

create table password_reset_tokens (
    id          uuid primary key,
    user_id     uuid         not null references users (id) on delete cascade,
    token_hash  varchar(100) not null unique,
    expires_at  timestamptz  not null,
    used        boolean      not null default false,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null
);

-- ============ ORGANIZATIONS (hospital, lab, pharmacy, welfare hub, service provider) ============
create table organizations (
    id                   uuid primary key,
    type                 varchar(30)  not null,
    name                 varchar(160) not null,
    description          text,
    registration_number  varchar(80),
    address              varchar(300),
    city                 varchar(80),
    state                varchar(80),
    phone                varchar(30),
    email                varchar(160),
    website              varchar(300),
    opening_hours        varchar(200),
    facilities           text[]       not null default '{}',
    animal_types         text[]       not null default '{}',
    emergency_services   boolean      not null default false,
    home_service         boolean      not null default false,
    online_consultation  boolean      not null default false,
    photo_url            varchar(500),
    verification_status  varchar(20)  not null,
    verification_notes   text,
    rating               numeric(3, 2) not null default 0,
    rating_count         int          not null default 0,
    owner_id             uuid         not null references users (id),
    created_at           timestamptz  not null,
    updated_at           timestamptz  not null
);
create index ix_org_search on organizations (type, verification_status, city);
create index ix_org_owner on organizations (owner_id);

create table organization_members (
    id               uuid primary key,
    organization_id  uuid        not null references organizations (id) on delete cascade,
    user_id          uuid        not null references users (id) on delete cascade,
    member_role      varchar(20) not null,
    created_at       timestamptz not null,
    updated_at       timestamptz not null,
    unique (organization_id, user_id)
);

create table org_services (
    id                uuid primary key,
    organization_id   uuid         not null references organizations (id) on delete cascade,
    name              varchar(160) not null,
    category          varchar(40)  not null,
    description       text,
    price             numeric(10, 2),
    duration_minutes  int,
    created_at        timestamptz  not null,
    updated_at        timestamptz  not null
);
create index ix_org_services_org on org_services (organization_id);

-- ============ PETS & HEALTH RECORDS ============
create table pets (
    id                   uuid primary key,
    owner_id             uuid         not null references users (id) on delete cascade,
    name                 varchar(80)  not null,
    animal_type          varchar(30)  not null,
    breed                varchar(80),
    gender               varchar(10),
    date_of_birth        date,
    weight_kg            numeric(6, 2),
    colour               varchar(60),
    photo_url            varchar(500),
    microchip_number     varchar(60),
    allergies            text,
    existing_conditions  text,
    current_medications  text,
    created_at           timestamptz  not null,
    updated_at           timestamptz  not null
);
create index ix_pets_owner on pets (owner_id);

create table medical_records (
    id              uuid primary key,
    pet_id          uuid         not null references pets (id) on delete cascade,
    record_type     varchar(30)  not null,
    title           varchar(200) not null,
    description     text,
    record_date     date         not null,
    doctor_id       uuid,
    doctor_name     varchar(120),
    appointment_id  uuid,
    attachment_url  varchar(500),
    weight_kg       numeric(6, 2),
    created_by      uuid,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null
);
create index ix_medrec_pet on medical_records (pet_id, record_date desc);

create table prescriptions (
    id              uuid primary key,
    pet_id          uuid         not null references pets (id) on delete cascade,
    doctor_id       uuid         not null,
    doctor_name     varchar(120),
    appointment_id  uuid,
    notes           text,
    issued_date     date         not null,
    valid_until     date         not null,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null
);
create index ix_rx_pet on prescriptions (pet_id);

create table prescription_items (
    id               uuid primary key,
    prescription_id  uuid         not null references prescriptions (id) on delete cascade,
    medicine_name    varchar(160) not null,
    dosage           varchar(80),
    frequency        varchar(80),
    duration         varchar(80),
    instructions     text,
    created_at       timestamptz  not null,
    updated_at       timestamptz  not null
);

create table vaccination_reminders (
    id             uuid primary key,
    pet_id         uuid         not null references pets (id) on delete cascade,
    title          varchar(200) not null,
    reminder_type  varchar(30)  not null,
    due_date       date         not null,
    notes          text,
    status         varchar(20)  not null,
    notified       boolean      not null default false,
    created_by     uuid,
    created_at     timestamptz  not null,
    updated_at     timestamptz  not null
);
create index ix_reminder_due on vaccination_reminders (status, due_date);

-- ============ DOCTORS ============
create table doctors (
    id                   uuid primary key,
    user_id              uuid         not null unique references users (id) on delete cascade,
    full_name            varchar(120) not null,
    qualification        varchar(160),
    registration_number  varchar(80),
    specialization       varchar(120),
    experience_years     int          not null default 0,
    bio                  text,
    photo_url            varchar(500),
    hospital_id          uuid references organizations (id) on delete set null,
    city                 varchar(80),
    state                varchar(80),
    phone                varchar(30),
    email                varchar(160),
    languages            text[]       not null default '{}',
    consultation_types   text[]       not null default '{}',
    service_areas        text[]       not null default '{}',
    clinic_fee           numeric(10, 2) not null default 0,
    home_visit_fee       numeric(10, 2) not null default 0,
    online_fee           numeric(10, 2) not null default 0,
    slot_minutes         int          not null default 30,
    verification_status  varchar(20)  not null,
    verification_notes   text,
    rating               numeric(3, 2) not null default 0,
    rating_count         int          not null default 0,
    created_at           timestamptz  not null,
    updated_at           timestamptz  not null
);
create index ix_doctor_search on doctors (verification_status, city, specialization);
create index ix_doctor_hospital on doctors (hospital_id);

create table doctor_availability (
    id                 uuid primary key,
    doctor_id          uuid        not null references doctors (id) on delete cascade,
    day_of_week        varchar(10) not null,
    start_time         time        not null,
    end_time           time        not null,
    consultation_type  varchar(20) not null,
    created_at         timestamptz not null,
    updated_at         timestamptz not null,
    check (end_time > start_time)
);
create index ix_avail_doctor on doctor_availability (doctor_id);

create table doctor_blocked_dates (
    id            uuid primary key,
    doctor_id     uuid        not null references doctors (id) on delete cascade,
    blocked_date  date        not null,
    reason        varchar(200),
    created_at    timestamptz not null,
    updated_at    timestamptz not null,
    unique (doctor_id, blocked_date)
);

-- ============ APPOINTMENTS ============
create table appointments (
    id                 uuid primary key,
    pet_id             uuid         not null references pets (id) on delete cascade,
    owner_id           uuid         not null references users (id) on delete cascade,
    doctor_id          uuid         not null references doctors (id) on delete cascade,
    hospital_id        uuid,
    pet_name           varchar(80),
    owner_name         varchar(120),
    doctor_name        varchar(120),
    consultation_type  varchar(20)  not null,
    start_time         timestamptz  not null,
    end_time           timestamptz  not null,
    status             varchar(20)  not null,
    reason             text,
    doctor_notes       text,
    cancel_reason      text,
    fee                numeric(10, 2) not null default 0,
    payment_status     varchar(20)  not null,
    reviewed           boolean      not null default false,
    reminder_sent      boolean      not null default false,
    created_at         timestamptz  not null,
    updated_at         timestamptz  not null,
    check (end_time > start_time)
);
create index ix_appt_owner on appointments (owner_id, start_time desc);
create index ix_appt_doctor on appointments (doctor_id, start_time);

-- Database-level double-booking protection: no two active appointments for the same doctor may overlap.
alter table appointments
    add constraint ex_appt_no_overlap
    exclude using gist (doctor_id with =, tstzrange(start_time, end_time, '[)') with &&)
    where (status in ('PENDING', 'CONFIRMED', 'RESCHEDULED'));

-- ============ LABORATORY ============
create table diagnostic_tests (
    id                uuid primary key,
    laboratory_id     uuid         not null references organizations (id) on delete cascade,
    name              varchar(160) not null,
    category          varchar(60)  not null,
    description       text,
    sample_type       varchar(60),
    price             numeric(10, 2) not null,
    home_collection   boolean      not null default false,
    turnaround_hours  int          not null default 24,
    created_at        timestamptz  not null,
    updated_at        timestamptz  not null
);
create index ix_tests_lab on diagnostic_tests (laboratory_id);

create table lab_bookings (
    id               uuid primary key,
    pet_id           uuid         not null references pets (id) on delete cascade,
    owner_id         uuid         not null references users (id) on delete cascade,
    laboratory_id    uuid         not null references organizations (id) on delete cascade,
    test_id          uuid         not null references diagnostic_tests (id) on delete cascade,
    pet_name         varchar(80),
    owner_name       varchar(120),
    test_name        varchar(160),
    laboratory_name  varchar(160),
    scheduled_at     timestamptz  not null,
    home_collection  boolean      not null default false,
    address          varchar(300),
    status           varchar(20)  not null,
    price            numeric(10, 2) not null,
    report_summary   text,
    report_url       varchar(500),
    created_at       timestamptz  not null,
    updated_at       timestamptz  not null
);
create index ix_labbook_owner on lab_bookings (owner_id);
create index ix_labbook_lab on lab_bookings (laboratory_id);

-- ============ PHARMACY ============
create table medicines (
    id                     uuid primary key,
    pharmacy_id            uuid         not null references organizations (id) on delete cascade,
    name                   varchar(160) not null,
    manufacturer           varchar(160),
    category               varchar(60),
    description            text,
    price                  numeric(10, 2) not null,
    stock                  int          not null default 0 check (stock >= 0),
    prescription_required  boolean      not null default false,
    batch_number           varchar(60),
    expiry_date            date,
    photo_url              varchar(500),
    version                int          not null default 0,
    created_at             timestamptz  not null,
    updated_at             timestamptz  not null
);
create index ix_medicine_pharmacy on medicines (pharmacy_id);

create table medicine_orders (
    id                uuid primary key,
    pharmacy_id       uuid         not null references organizations (id) on delete cascade,
    owner_id          uuid         not null references users (id) on delete cascade,
    owner_name        varchar(120),
    pharmacy_name     varchar(160),
    prescription_id   uuid,
    status            varchar(20)  not null,
    total             numeric(10, 2) not null,
    delivery_address  varchar(300),
    created_at        timestamptz  not null,
    updated_at        timestamptz  not null
);
create index ix_order_owner on medicine_orders (owner_id);
create index ix_order_pharmacy on medicine_orders (pharmacy_id);

create table medicine_order_items (
    id             uuid primary key,
    order_id       uuid         not null references medicine_orders (id) on delete cascade,
    medicine_id    uuid         not null,
    medicine_name  varchar(160) not null,
    quantity       int          not null check (quantity > 0),
    unit_price     numeric(10, 2) not null,
    created_at     timestamptz  not null,
    updated_at     timestamptz  not null
);

-- ============ MARKETPLACE ============
create table marketplace_listings (
    id                uuid primary key,
    seller_id         uuid         not null references users (id) on delete cascade,
    seller_name       varchar(120),
    title             varchar(160) not null,
    description       text,
    animal_type       varchar(30)  not null,
    breed             varchar(80),
    age_months        int,
    gender            varchar(10),
    city              varchar(80),
    state             varchar(80),
    health_info       text,
    vaccinated        boolean      not null default false,
    price             numeric(10, 2),
    photo_url         varchar(500),
    contact_phone     varchar(30),
    status            varchar(20)  not null,
    moderation_notes  text,
    report_count      int          not null default 0,
    expires_at        date,
    created_at        timestamptz  not null,
    updated_at        timestamptz  not null
);
create index ix_listing_search on marketplace_listings (status, animal_type, city);

create table listing_reports (
    id          uuid primary key,
    listing_id  uuid         not null references marketplace_listings (id) on delete cascade,
    reporter_id uuid         not null,
    reason      varchar(500) not null,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null
);

create table listing_favorites (
    id          uuid primary key,
    listing_id  uuid        not null references marketplace_listings (id) on delete cascade,
    user_id     uuid        not null references users (id) on delete cascade,
    created_at  timestamptz not null,
    updated_at  timestamptz not null,
    unique (listing_id, user_id)
);

-- ============ ADOPTION & WELFARE ============
create table adoption_listings (
    id                   uuid primary key,
    organization_id      uuid         not null references organizations (id) on delete cascade,
    organization_name    varchar(160),
    kind                 varchar(20)  not null,
    name                 varchar(80)  not null,
    animal_type          varchar(30)  not null,
    breed                varchar(80),
    age_months           int,
    gender               varchar(10),
    health_status        text,
    vaccination_details  text,
    rescue_background    text,
    city                 varchar(80),
    requirements         text,
    photo_url            varchar(500),
    status               varchar(20)  not null,
    created_at           timestamptz  not null,
    updated_at           timestamptz  not null
);
create index ix_adopt_search on adoption_listings (status, animal_type, city);

create table adoption_applications (
    id               uuid primary key,
    listing_id       uuid         not null references adoption_listings (id) on delete cascade,
    applicant_id     uuid         not null references users (id) on delete cascade,
    applicant_name   varchar(120),
    listing_name     varchar(80),
    organization_id  uuid         not null,
    message          text,
    home_type        varchar(40),
    has_other_pets   boolean      not null default false,
    phone            varchar(30),
    status           varchar(20)  not null,
    org_notes        text,
    created_at       timestamptz  not null,
    updated_at       timestamptz  not null,
    unique (listing_id, applicant_id)
);
create index ix_app_org on adoption_applications (organization_id);

create table lost_found_posts (
    id                  uuid primary key,
    user_id             uuid         not null references users (id) on delete cascade,
    user_name           varchar(120),
    post_type           varchar(10)  not null,
    animal_type         varchar(30)  not null,
    pet_name            varchar(80),
    description         text         not null,
    last_seen_location  varchar(300),
    city                varchar(80),
    seen_at             date,
    contact_phone       varchar(30),
    photo_url           varchar(500),
    status              varchar(20)  not null,
    created_at          timestamptz  not null,
    updated_at          timestamptz  not null
);
create index ix_lostfound on lost_found_posts (status, city);

-- ============ DISEASE INFORMATION & ALERTS ============
create table disease_reports (
    id                 uuid primary key,
    reporter_id        uuid         not null references users (id) on delete cascade,
    reporter_name      varchar(120),
    animal_type        varchar(30)  not null,
    suspected_disease  varchar(160),
    symptoms           text         not null,
    location           varchar(300),
    city               varchar(80),
    state              varchar(80),
    affected_count     int          not null default 1,
    date_observed      date         not null,
    supporting_info    text,
    photo_url          varchar(500),
    status             varchar(20)  not null,
    reviewer_notes     text,
    reviewed_by        uuid,
    created_at         timestamptz  not null,
    updated_at         timestamptz  not null
);
create index ix_disease_report_status on disease_reports (status);

create table disease_alerts (
    id                   uuid primary key,
    report_id            uuid,
    title                varchar(200) not null,
    disease_name         varchar(160) not null,
    species              text[]       not null default '{}',
    symptoms             text,
    transmission         text,
    preventive_measures  text,
    vaccination_info     text,
    recommended_actions  text,
    city                 varchar(80),
    state                varchar(80),
    region_label         varchar(200),
    status               varchar(20)  not null,
    severity             varchar(10)  not null,
    sources              text[]       not null default '{}',
    published            boolean      not null default false,
    published_at         timestamptz,
    published_by         uuid,
    created_at           timestamptz  not null,
    updated_at           timestamptz  not null
);
create index ix_alert_public on disease_alerts (published, status);

-- ============ COMMUNITY ============
create table communities (
    id            uuid primary key,
    name          varchar(120) not null unique,
    description   text,
    category      varchar(40),
    cover_url     varchar(500),
    created_by    uuid,
    member_count  int          not null default 0,
    created_at    timestamptz  not null,
    updated_at    timestamptz  not null
);

create table community_members (
    id            uuid primary key,
    community_id  uuid        not null references communities (id) on delete cascade,
    user_id       uuid        not null references users (id) on delete cascade,
    created_at    timestamptz not null,
    updated_at    timestamptz not null,
    unique (community_id, user_id)
);

create table community_posts (
    id             uuid primary key,
    community_id   uuid         not null references communities (id) on delete cascade,
    author_id      uuid         not null references users (id) on delete cascade,
    author_name    varchar(120),
    content        text         not null,
    image_url      varchar(500),
    educational    boolean      not null default false,
    like_count     int          not null default 0,
    comment_count  int          not null default 0,
    report_count   int          not null default 0,
    hidden         boolean      not null default false,
    created_at     timestamptz  not null,
    updated_at     timestamptz  not null
);
create index ix_posts_community on community_posts (community_id, created_at desc);

create table post_comments (
    id           uuid primary key,
    post_id      uuid         not null references community_posts (id) on delete cascade,
    author_id    uuid         not null references users (id) on delete cascade,
    author_name  varchar(120),
    content      text         not null,
    created_at   timestamptz  not null,
    updated_at   timestamptz  not null
);
create index ix_comments_post on post_comments (post_id);

create table post_likes (
    id          uuid primary key,
    post_id     uuid        not null references community_posts (id) on delete cascade,
    user_id     uuid        not null references users (id) on delete cascade,
    created_at  timestamptz not null,
    updated_at  timestamptz not null,
    unique (post_id, user_id)
);

-- ============ CROSS-CUTTING ============
create table notifications (
    id          uuid primary key,
    user_id     uuid         not null references users (id) on delete cascade,
    type        varchar(40)  not null,
    title       varchar(200) not null,
    message     text,
    link        varchar(300),
    is_read     boolean      not null default false,
    created_at  timestamptz  not null,
    updated_at  timestamptz  not null
);
create index ix_notif_user on notifications (user_id, created_at desc);

create table reviews (
    id              uuid primary key,
    target_type     varchar(20)  not null,
    target_id       uuid         not null,
    appointment_id  uuid         not null unique,
    author_id       uuid         not null references users (id) on delete cascade,
    author_name     varchar(120),
    rating          int          not null check (rating between 1 and 5),
    comment         text,
    created_at      timestamptz  not null,
    updated_at      timestamptz  not null
);
create index ix_reviews_target on reviews (target_type, target_id);

create table articles (
    id           uuid primary key,
    title        varchar(200) not null,
    category     varchar(60)  not null,
    summary      text,
    body         text         not null,
    author_name  varchar(120),
    reviewed     boolean      not null default true,
    created_at   timestamptz  not null,
    updated_at   timestamptz  not null
);

create table audit_logs (
    id           uuid primary key,
    actor_id     uuid,
    actor_email  varchar(160),
    action       varchar(80)  not null,
    entity_type  varchar(60),
    entity_id    varchar(60),
    details      text,
    ip           varchar(64),
    created_at   timestamptz  not null,
    updated_at   timestamptz  not null
);
create index ix_audit_created on audit_logs (created_at desc);
