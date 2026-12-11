import sqlite3
from pathlib import Path

MIGRATION = (
    Path(__file__).resolve().parents[1]
    / "migrations"
    / "noor-alabad-public-site"
    / "0002_memberships.sql"
)


def expect_integrity_error(connection: sqlite3.Connection, statement: str, values: tuple) -> None:
    try:
        connection.execute(statement, values)
    except sqlite3.IntegrityError:
        return
    raise AssertionError(f"Expected SQLite integrity constraint to reject: {statement}")


def main() -> None:
    if not MIGRATION.is_file():
        raise SystemExit(f"Membership migration not found: {MIGRATION}")

    connection = sqlite3.connect(":memory:")
    sql = MIGRATION.read_text(encoding="utf-8")
    connection.executescript(sql)
    connection.executescript(sql)

    connection.execute(
        """
        INSERT INTO membership_entitlements
          (user_uid, plan_code, status, starts_at, expires_at, updated_at)
        VALUES (?, ?, ?, ?, ?, ?)
        """,
        (
            "test-user",
            "plus_yearly",
            "active",
            "2026-12-11T00:00:00.000Z",
            "2027-12-11T00:00:00.000Z",
            "2026-12-11T00:00:00.000Z",
        ),
    )

    order_insert = """
        INSERT INTO membership_orders
          (id, user_uid, plan_code, provider, provider_payment_id,
           amount_minor, currency, status, created_at, paid_at)
        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
    """
    connection.execute(
        order_insert,
        (
            "order-1",
            "test-user",
            "plus_yearly",
            "manual",
            "payment-1",
            999,
            "USD",
            "paid",
            "2026-12-11T00:00:00.000Z",
            "2026-12-11T00:01:00.000Z",
        ),
    )

    expect_integrity_error(
        connection,
        """
        INSERT INTO membership_entitlements (user_uid, plan_code, status, updated_at)
        VALUES (?, ?, ?, ?)
        """,
        ("bad-user", "unknown-plan", "active", "now"),
    )
    expect_integrity_error(
        connection,
        """
        INSERT INTO membership_entitlements (user_uid, plan_code, status, expires_at, updated_at)
        VALUES (?, ?, ?, ?, ?)
        """,
        ("missing-start", "plus_yearly", "active", "2027-12-11T00:00:00.000Z", "now"),
    )
    expect_integrity_error(
        connection,
        """
        INSERT INTO membership_entitlements (user_uid, plan_code, status, starts_at, updated_at)
        VALUES (?, ?, ?, ?, ?)
        """,
        ("missing-expiry", "plus_yearly", "active", "2026-12-11T00:00:00.000Z", "now"),
    )
    expect_integrity_error(
        connection,
        order_insert,
        (
            "order-zero",
            "test-user",
            "plus_yearly",
            "manual",
            "payment-zero",
            0,
            "USD",
            "paid",
            "2026-12-11T00:00:00.000Z",
            "2026-12-11T00:01:00.000Z",
        ),
    )
    expect_integrity_error(
        connection,
        order_insert,
        (
            "order-lowercase-currency",
            "test-user",
            "plus_yearly",
            "manual",
            "payment-lowercase",
            999,
            "usd",
            "paid",
            "2026-12-11T00:00:00.000Z",
            "2026-12-11T00:01:00.000Z",
        ),
    )
    expect_integrity_error(
        connection,
        order_insert,
        (
            "order-paid-without-date",
            "test-user",
            "plus_yearly",
            "manual",
            "payment-no-paid-at",
            999,
            "USD",
            "paid",
            "2026-12-11T00:00:00.000Z",
            None,
        ),
    )
    expect_integrity_error(
        connection,
        order_insert,
        (
            "order-negative",
            "test-user",
            "plus_yearly",
            "manual",
            "payment-negative",
            -1,
            "USD",
            "paid",
            "2026-12-11T00:00:00.000Z",
            "2026-12-11T00:01:00.000Z",
        ),
    )
    expect_integrity_error(
        connection,
        order_insert,
        (
            "order-duplicate-payment",
            "test-user",
            "plus_yearly",
            "manual",
            "payment-1",
            999,
            "USD",
            "paid",
            "2026-12-11T00:02:00.000Z",
            "2026-12-11T00:03:00.000Z",
        ),
    )
    expect_integrity_error(
        connection,
        """
        INSERT INTO referrals (id, referrer_uid, referred_uid, status, created_at)
        VALUES (?, ?, ?, ?, ?)
        """,
        ("ref-self", "test-user", "test-user", "pending", "now"),
    )

    rows = connection.execute(
        """
        SELECT id, plan_code, provider, amount_minor, currency, status, created_at, paid_at
        FROM membership_orders
        WHERE user_uid = ?
        ORDER BY created_at DESC, id DESC
        LIMIT ?
        """,
        ("test-user", 26),
    ).fetchall()
    assert len(rows) == 1, "Order history query should return the inserted user's order"

    print("Noor membership migration tests passed.")


if __name__ == "__main__":
    main()
