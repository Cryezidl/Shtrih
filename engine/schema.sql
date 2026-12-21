CREATE TABLE IF NOT EXISTS exercises (
    id TEXT PRIMARY KEY NOT NULL
);
INSERT OR IGNORE INTO exercises VALUES ('line'), ('circle'), ('free'), ('depth'), ('cube');

CREATE TABLE IF NOT EXISTS rounds (
    id TEXT PRIMARY KEY NOT NULL,
    exercise TEXT NOT NULL REFERENCES exercises(id),
    level INTEGER NOT NULL CHECK(level BETWEEN 1 AND 3),
    started TEXT DEFAULT CURRENT_TIMESTAMP,
    finished TEXT,
    total INTEGER CHECK(total BETWEEN 0 AND 500)
);
CREATE TABLE IF NOT EXISTS attempts (
    id INTEGER PRIMARY KEY,
    round_id TEXT NOT NULL REFERENCES rounds(id),
    task INTEGER NOT NULL CHECK(task BETWEEN 1 AND 5),
    created TEXT DEFAULT CURRENT_TIMESTAMP,
    target TEXT NOT NULL,
    stroke TEXT NOT NULL,
    score INTEGER NOT NULL CHECK(score BETWEEN 0 AND 100),
    metrics TEXT NOT NULL,
    mark TEXT NOT NULL,
    hint TEXT NOT NULL
);
CREATE INDEX IF NOT EXISTS by_task ON attempts(round_id, task);
