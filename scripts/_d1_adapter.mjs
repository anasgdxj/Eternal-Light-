import { execFileSync } from "node:child_process";
/**
 * Lightweight Cloudflare D1-compatible SQLite adapter backed by Python's built-in sqlite3 module
 * for deterministic parameterized query execution in Node tests.
 */
export function createD1Adapter(dbPath) {
  const pyRunner = `
import json, sqlite3, sys
payload = json.loads(sys.stdin.read())
conn = sqlite3.connect(payload["db"])
conn.row_factory = sqlite3.Row
conn.execute("PRAGMA foreign_keys = ON")
cur = conn.cursor()
mode = payload["mode"]
sql = payload["sql"]
params = payload.get("params", [])
if mode == "exec":
    conn.executescript(sql)
    conn.commit()
    print(json.dumps({"ok": True}))
else:
    cur.execute(sql, params)
    if mode == "first":
        row = cur.fetchone()
        print(json.dumps({"row": dict(row) if row else None}))
    elif mode == "all":
        rows = [dict(r) for r in cur.fetchall()]
        print(json.dumps({"results": rows}))
    elif mode == "run":
        conn.commit()
        print(json.dumps({"changes": cur.rowcount}))
conn.close()
`;

  function execPy(mode, sql, params = []) {
    const out = execFileSync("python3", ["-c", pyRunner], {
      input: JSON.stringify({ db: dbPath, mode, sql, params }),
      encoding: "utf8"
    });
    return JSON.parse(out);
  }

  return {
    execScript(sql) {
      return execPy("exec", sql);
    },
    prepare(sql) {
      let boundParams = [];
      const stmt = {
        bind(...args) {
          boundParams = args.map(v => (v === undefined ? null : v));
          return stmt;
        },
        async first() {
          return execPy("first", sql, boundParams).row;
        },
        async all() {
          return { results: execPy("all", sql, boundParams).results };
        },
        async run() {
          const res = execPy("run", sql, boundParams);
          return { success: true, meta: { changes: res.changes } };
        }
      };
      return stmt;
    }
  };
}

