#!/usr/bin/env python3
"""
Builds app/src/main/assets/niva_catalog.db (SQLite + FTS4) from:
  - ifct2017.json (542 Indian foods, 209 nutrients, 20 groups)
  - indb_recipes.json (1,014 cooked Indian recipes)
  - usda_foods.json (8,217 USDA Foundation + SR Legacy whole foods)
  - usda_version.json

Also sanitizes the known IFCT 2017 1,000x unit-shift bug on vitb6c (Vitamin B6)
and biot (Vitamin B7/Biotin) in Fish/Shellfish/Mollusks (Groups P, Q, R, S).
"""
import gzip
import json
import os
import sqlite3
import sys

ROOT_DIR = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
DATA_DIR = os.path.join(ROOT_DIR, "data")
ASSETS_DIR = os.path.join(ROOT_DIR, "app", "src", "main", "assets")
OUT_DB = os.path.join(ASSETS_DIR, "niva_catalog.db")


def load_json_maybe_gz(path):
    with open(path, "rb") as f:
        raw = f.read()
    if len(raw) >= 2 and raw[0] == 0x1F and raw[1] == 0x8B:
        return json.loads(gzip.decompress(raw).decode("utf-8"))
    return json.loads(raw.decode("utf-8"))
CATALOG_SCHEMA_VERSION = "1"


def main():
    if os.path.exists(OUT_DB):
        os.remove(OUT_DB)

    conn = sqlite3.connect(OUT_DB)
    cur = conn.cursor()
    cur.executescript("""
    PRAGMA page_size = 4096;
    PRAGMA journal_mode = OFF;
    PRAGMA synchronous = OFF;

    CREATE TABLE meta (
        key TEXT PRIMARY KEY,
        value TEXT NOT NULL
    );

    CREATE TABLE nutrients (
        code TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        tags TEXT NOT NULL,
        factor REAL NOT NULL,
        unit TEXT NOT NULL,
        chapter TEXT NOT NULL,
        depth INTEGER NOT NULL,
        is_aggregate INTEGER NOT NULL,
        rda_male REAL,
        rda_female REAL,
        upper_limit REAL
    );

    CREATE TABLE groups (
        code TEXT PRIMARY KEY,
        name TEXT NOT NULL,
        entries INTEGER NOT NULL,
        tags TEXT NOT NULL
    );

    CREATE TABLE foods (
        code TEXT PRIMARY KEY,
        source TEXT NOT NULL,
        name TEXT NOT NULL,
        scientific_name TEXT NOT NULL,
        local_names TEXT NOT NULL,
        group_name TEXT NOT NULL,
        regions INTEGER NOT NULL,
        tags TEXT NOT NULL,
        default_grams INTEGER,
        values_json TEXT NOT NULL,
        errors_json TEXT NOT NULL
    );

    CREATE INDEX idx_foods_source ON foods(source);
    CREATE INDEX idx_foods_group ON foods(group_name);

    CREATE VIRTUAL TABLE foods_fts USING fts4(
        code,
        source,
        name,
        local_names,
        scientific_name,
        group_name,
        notindexed=code,
        notindexed=source,
        tokenize=unicode61
    );
    """)

    # 1. IFCT 2017
    ifct = load_json_maybe_gz(os.path.join(DATA_DIR, "ifct2017.json"))

    for n in ifct["nutrients"]:
        cur.execute(
            "INSERT INTO nutrients VALUES (?,?,?,?,?,?,?,?,?,?,?)",
            (
                n["c"], n["n"], n.get("t", ""), n.get("f", 1.0), n.get("u", "g"),
                n["ch"], n.get("d", 0), n.get("agg", 0), n.get("rm"), n.get("rf"), n.get("ul"),
            ),
        )

    for g in ifct["groups"]:
        cur.execute(
            "INSERT INTO groups VALUES (?,?,?,?)",
            (g["c"], g["g"], g.get("e", 0), g.get("t", "")),
        )

    ifct_count = 0
    for x in ifct["foods"]:
        code = x["code"]
        vals = dict(x.get("v", {}))
        # Sanitize IFCT 2017 1,000x unit-shift in Groups P, Q, R, S for vitb6c & biot
        if code[:1] in ("P", "Q", "R", "S"):
            if vals.get("vitb6c", 0) > 0.005:
                vals["vitb6c"] = vals["vitb6c"] / 1000.0
            if vals.get("biot", 0) > 0.0001:
                vals["biot"] = vals["biot"] / 1000.0
        vjson = json.dumps(vals, separators=(",", ":"))
        ejson = json.dumps(x.get("e", {}), separators=(",", ":"))
        cur.execute(
            "INSERT INTO foods VALUES (?,?,?,?,?,?,?,?,?,?,?)",
            (
                code, "ifct", x["name"], x.get("scie", ""), x.get("lang", ""),
                x.get("grup", ""), x.get("regn", 0), x.get("tags", ""), None, vjson, ejson,
            ),
        )
        cur.execute(
            "INSERT INTO foods_fts VALUES (?,?,?,?,?,?)",
            (code, "ifct", x["name"], x.get("lang", ""), x.get("scie", ""), x.get("grup", "")),
        )
        ifct_count += 1

    # 2. INDB Cooked Recipes
    indb = load_json_maybe_gz(os.path.join(DATA_DIR, "indb_recipes.json"))
    indb_count = 0
    seen_codes = set()
    for x in indb:
        code = x["c"]
        name = x["n"]
        grp = x.get("g", "Indian Cooked Recipes")
        tags = x.get("t", "vegetarian veg")
        dg = x.get("dg")
        vjson = json.dumps(x.get("v", {}), separators=(",", ":"))
        if code in seen_codes:
            cur.execute("DELETE FROM foods_fts WHERE code = ?", (code,))
        else:
            seen_codes.add(code)
            indb_count += 1
        cur.execute(
            "INSERT OR REPLACE INTO foods VALUES (?,?,?,?,?,?,?,?,?,?,?)",
            (code, "indb", name, "", "", grp, 0, tags, dg, vjson, "{}"),
        )
        cur.execute(
            "INSERT INTO foods_fts VALUES (?,?,?,?,?,?)",
            (code, "indb", name, "", "", grp),
        )

    # 3. USDA Foundation + SR Legacy
    usda = load_json_maybe_gz(os.path.join(DATA_DIR, "usda_foods.json"))
    usda_ver = load_json_maybe_gz(os.path.join(DATA_DIR, "usda_version.json")).get("version", "v2025.1")

    usda_count = 0
    for x in usda:
        code = x["c"]
        name = x["n"]
        grp = x.get("g", "USDA")
        tags = x.get("t", "")
        dg = x.get("dg")
        vjson = json.dumps(x.get("v", {}), separators=(",", ":"))
        if code in seen_codes:
            cur.execute("DELETE FROM foods_fts WHERE code = ?", (code,))
        else:
            seen_codes.add(code)
            usda_count += 1
        cur.execute(
            "INSERT OR REPLACE INTO foods VALUES (?,?,?,?,?,?,?,?,?,?,?)",
            (code, "usda", name, "", "", grp, 0, tags, dg, vjson, "{}"),
        )
        cur.execute(
            "INSERT INTO foods_fts VALUES (?,?,?,?,?,?)",
            (code, "usda", name, "", "", grp),
        )

    cur.executemany(
        "INSERT INTO meta VALUES (?,?)",
        [
            ("schema_version", CATALOG_SCHEMA_VERSION),
            ("usda_version", usda_ver),
            ("ifct_count", str(ifct_count)),
            ("indb_count", str(indb_count)),
            ("usda_count", str(usda_count)),
        ],
    )

    cur.execute("INSERT INTO foods_fts(foods_fts) VALUES('optimize')")
    conn.commit()
    cur.execute("VACUUM")
    conn.close()

    mb = os.path.getsize(OUT_DB) / (1024 * 1024)
    print(f"Built {OUT_DB} ({mb:.2f} MB) — IFCT={ifct_count}, INDB={indb_count}, USDA={usda_count}, usda_ver={usda_ver}")


if __name__ == "__main__":
    main()
