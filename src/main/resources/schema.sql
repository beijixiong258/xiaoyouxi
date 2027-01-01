CREATE TABLE IF NOT EXISTS community (
    id INTEGER PRIMARY KEY CHECK (id = 1),
    name TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS dorm_room (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    layout_key TEXT NOT NULL,
    room_index INTEGER NOT NULL UNIQUE
);

CREATE TABLE IF NOT EXISTS member (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    username TEXT NOT NULL UNIQUE,
    password_hash TEXT NOT NULL,
    nickname TEXT NOT NULL,
    room_id INTEGER NOT NULL REFERENCES dorm_room(id),
    slot INTEGER NOT NULL CHECK (slot > 0),
    color TEXT NOT NULL,
    admin INTEGER NOT NULL DEFAULT 0,
    enabled INTEGER NOT NULL DEFAULT 1,
    must_change INTEGER NOT NULL DEFAULT 1,
    auth_version INTEGER NOT NULL DEFAULT 1,
    room_message_floor INTEGER NOT NULL DEFAULT 0,
    UNIQUE (room_id, slot)
);

CREATE TABLE IF NOT EXISTS chat_message (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    author_id INTEGER NOT NULL REFERENCES member(id),
    channel TEXT NOT NULL CHECK (channel IN ('ALL','ROOM','NOTE')),
    room_id INTEGER REFERENCES dorm_room(id),
    target_id INTEGER REFERENCES member(id),
    text TEXT NOT NULL,
    sent_at INTEGER NOT NULL
);
CREATE INDEX IF NOT EXISTS idx_message_scope ON chat_message(channel, room_id, id);
CREATE INDEX IF NOT EXISTS idx_note_recipient ON chat_message(target_id, id);
