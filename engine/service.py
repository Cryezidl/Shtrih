"""Один запрос на процесс. Ответ — строка полей, разделённых табуляцией."""
import json
import sqlite3
import sys
from contextlib import closing
from pathlib import Path

from engine.geometry import evaluate


def progress(db):
    strokes, best = db.execute(
        "SELECT count(*), coalesce(max(score),0) FROM attempts").fetchone()
    rounds, kinds, advanced, record = db.execute("""
        SELECT count(*), count(DISTINCT CASE WHEN exercise='depth' THEN 'cube' ELSE exercise END), coalesce(sum(level=3),0),
               coalesce(max(total),0)
        FROM rounds WHERE total IS NOT NULL
    """).fetchone()
    return f"P|{strokes}|{rounds}|{best}|{kinds}|{advanced}|{record}"


def handle(req, path="shtrih.sqlite"):
    action = req["action"]
    if action == "progress":
        if not Path(path).exists():
            return ["P|0|0|0|0|0|0"]
        with closing(sqlite3.connect(path)) as db:
            return [progress(db)]
    kind, level = req["kind"], req["level"]
    if action == "draw":
        outcome = evaluate(kind, *req["target"], req["stroke"])

    with closing(sqlite3.connect(path)) as db, db:
        db.execute("PRAGMA foreign_keys=ON")
        db.executescript(Path(__file__).with_name("schema.sql").read_text("utf8"))
        previous = db.execute("""
            SELECT total FROM rounds WHERE exercise=? AND level=? AND total IS NOT NULL
            ORDER BY finished DESC, rowid DESC LIMIT 1
        """, (kind, level)).fetchone()
        if action == "history":
            rounds = [f"R|{date}|{total}" for date, total in db.execute("""
                SELECT datetime(finished,'localtime'), total FROM rounds
                WHERE exercise=? AND level=? AND total IS NOT NULL
                ORDER BY finished DESC, rowid DESC LIMIT 5
            """, (kind, level))]
            attempts = [f"A|{date}|{score}" for date, score in db.execute("""
                SELECT datetime(created,'localtime'), score FROM attempts
                JOIN rounds ON rounds.id=round_id WHERE exercise=? AND level=?
                ORDER BY attempts.id DESC LIMIT 10
            """, (kind, level))]

            if rounds:
                best, = db.execute("""SELECT max(total) FROM rounds
                    WHERE exercise=? AND level=?""", (kind, level)).fetchone()
                return [f"B|{best}", *rounds, *attempts]
            return attempts

        rid = req["round"]
        db.execute("INSERT OR IGNORE INTO rounds(id,exercise,level) VALUES(?,?,?)",
                   (rid, kind, level))
        if not db.execute("""SELECT 1 FROM rounds WHERE id=? AND exercise=?
                          AND level=? AND total IS NULL""", (rid, kind, level)).fetchone():
            raise ValueError("Раунд уже закрыт или изменён.")
        if action == "draw":
            db.execute("""INSERT INTO attempts
                (round_id,task,target,stroke,score,metrics,mark,hint)
                VALUES(?,?,?,?,?,?,?,?)""",
                       (rid, req["task"], json.dumps(req["target"]), json.dumps(req["stroke"]),
                        outcome["score"], json.dumps(outcome["metrics"]),
                        json.dumps(outcome["mark"]), outcome["hint"]))
            return [outcome["score"], *outcome["mark"], outcome["hint"],
                    *outcome.get("reference", []), progress(db)]
        if action != "finish":
            raise ValueError("Неизвестная команда.")
        scores = db.execute("""SELECT score FROM attempts WHERE id IN
            (SELECT max(id) FROM attempts WHERE round_id=? GROUP BY task)""", (rid,)).fetchall()
        if len(scores) != 5:
            raise ValueError("Выполни все пять заданий.")
        total = sum(row[0] for row in scores)
        db.execute("UPDATE rounds SET finished=CURRENT_TIMESTAMP,total=? WHERE id=?", (total, rid))
        return [total, previous[0] if previous else -1, progress(db)]


if __name__ == "__main__":
    try:
        print("OK", *handle(json.load(sys.stdin)), sep="\t")
    except ValueError as error:
        print("ERR", error, sep="\t")
    except sqlite3.Error as error:
        print(error, file=sys.stderr)
        print("ERR\tНе удалось открыть или обновить базу SQLite.")
