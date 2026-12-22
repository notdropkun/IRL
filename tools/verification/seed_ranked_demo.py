from contextlib import closing
from datetime import date, timedelta
from pathlib import Path
import sqlite3
from subprocess import run
import tempfile


ADB = "C:/Users/Teseract/AppData/Local/Android/Sdk/platform-tools/adb.exe"
PACKAGE = "com.irl.app"


def adb(*args, check=True, data=None):
    return run([ADB, "-s", "emulator-5556", *args], input=data, capture_output=True, check=check)


if b"IRL_API_34" not in adb("emu", "avd", "name").stdout.splitlines():
    raise SystemExit("Dedicated IRL Android 14 AVD unavailable")

prefs = adb("exec-out", "run-as", PACKAGE, "cat", "shared_prefs/ranked_celebrations.xml").stdout
if b'<string name="tier">Bronze</string>' not in prefs:
    raise SystemExit("Open the fresh Creator build to seed the Bronze acknowledgement first")

adb("shell", "am", "force-stop", PACKAGE)
with tempfile.TemporaryDirectory(dir=Path(__file__).parent) as scratch:
    local_db = Path(scratch) / "irl.db"
    for suffix in ("", "-wal"):
        remote = adb("exec-out", "run-as", PACKAGE, "cat", "databases/irl.db" + suffix, check=False)
        if remote.returncode == 0:
            (local_db.parent / (local_db.name + suffix)).write_bytes(remote.stdout)
    if not local_db.is_file():
        raise SystemExit("Expected a database on the fresh Creator installation")

    with closing(sqlite3.connect(local_db)) as db:
        for week in range(5):
            start = date(2025, 1, 6) + timedelta(weeks=week)
            db.execute(
                """INSERT INTO weekly_evaluations
                   (periodStart, periodEnd, currentMillis, isValid, xpAwarded, zoneId, exclusionRevision,
                    maintainedGoal, rankGoalPointAwarded)
                   VALUES (?, ?, 1800000, 1, 0, 'UTC', 0, 1, 1)""",
                (start.isoformat(), (start + timedelta(days=6)).isoformat()),
            )
        db.execute("INSERT INTO achievements (id, unlockedAt, periodStart) VALUES ('steady_pace', 1739145600000, '2025-02-03')")
        db.commit()
        db.execute("PRAGMA wal_checkpoint(TRUNCATE)")
        db.execute("PRAGMA journal_mode=DELETE")
        if db.execute("PRAGMA integrity_check").fetchone() != ("ok",):
            raise SystemExit("Rank fixture failed integrity check")

    existing = adb("shell", "run-as", PACKAGE, "ls", "databases").stdout.splitlines()
    for name in ("irl.db-wal", "irl.db-shm", "irl.db-journal", "irl.db"):
        if name.encode() in existing:
            adb("shell", "run-as", PACKAGE, "mv", "databases/" + name, "databases/pre-ranked-" + name)
    fixture = local_db.read_bytes()
    adb("shell", "-T", f"run-as {PACKAGE} sh -c 'cat > databases/irl.db'", data=fixture)
    if adb("exec-out", "run-as", PACKAGE, "cat", "databases/irl.db").stdout != fixture:
        raise SystemExit("Emulator fixture did not match the prepared database")

print("Seeded five synthetic verified-week goal points and one Steady Pace achievement in the dedicated AVD")
