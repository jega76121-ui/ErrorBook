-- ErrorBook SQLite schema. Safe to run on every start: nothing is dropped or overwritten.

CREATE TABLE IF NOT EXISTS programming_languages (
    id               INTEGER PRIMARY KEY AUTOINCREMENT,
    name             TEXT NOT NULL UNIQUE,
    description      TEXT,
    color            TEXT NOT NULL DEFAULT '#6c757d',
    highlight_alias  TEXT
);

CREATE TABLE IF NOT EXISTS categories (
    id           INTEGER PRIMARY KEY AUTOINCREMENT,
    name         TEXT NOT NULL UNIQUE,
    description  TEXT,
    icon         TEXT NOT NULL DEFAULT 'bi-bug'
);

CREATE TABLE IF NOT EXISTS programming_errors (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    title           TEXT NOT NULL,
    error_message   TEXT NOT NULL,
    keywords        TEXT,
    description     TEXT NOT NULL,
    common_causes   TEXT,
    explanation     TEXT NOT NULL,
    solution_steps  TEXT NOT NULL,
    corrected_code  TEXT,
    view_count      INTEGER NOT NULL DEFAULT 0,
    language_id     INTEGER NOT NULL REFERENCES programming_languages(id),
    category_id     INTEGER NOT NULL REFERENCES categories(id),
    created_at      TEXT NOT NULL,
    updated_at      TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS idx_errors_language ON programming_errors(language_id);
CREATE INDEX IF NOT EXISTS idx_errors_category ON programming_errors(category_id);
CREATE INDEX IF NOT EXISTS idx_errors_created  ON programming_errors(created_at);
CREATE INDEX IF NOT EXISTS idx_errors_views    ON programming_errors(view_count);

CREATE TABLE IF NOT EXISTS related_errors (
    error_id          INTEGER NOT NULL REFERENCES programming_errors(id) ON DELETE CASCADE,
    related_error_id  INTEGER NOT NULL REFERENCES programming_errors(id) ON DELETE CASCADE,
    PRIMARY KEY (error_id, related_error_id)
);

CREATE TABLE IF NOT EXISTS admin_users (
    id             INTEGER PRIMARY KEY AUTOINCREMENT,
    username       TEXT NOT NULL UNIQUE,
    password_hash  TEXT NOT NULL,
    created_at     TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS app_settings (
    setting_key    TEXT PRIMARY KEY,
    setting_value  TEXT NOT NULL
);
