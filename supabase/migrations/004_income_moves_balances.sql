-- Migration 004: income and moves stay out of every spending total, and accounts get a balance date.
-- Design notes are in PRD_PLAN.md (income tracking), 13.13 and 13.24.
-- The phone app now saves money in as expenses rows with type 'income'.
-- The web app reads expenses only through expense_details, so limiting that view keeps every
-- web list and total about spending, with no web code change. Transfers stay out too.
-- Safe to run twice. CREATE OR REPLACE VIEW fails, changing nothing, if the live view has other columns.

-- A move between two own accounts needs a category, because expenses.category_id is required.
-- It uses one hidden category of kind 'transfer' per book. Pickers show only expense and income kinds.
-- The old rule came from an unnamed inline CHECK, so it is found by what it checks, not by its name.
DO $$
DECLARE c text;
BEGIN
  FOR c IN SELECT conname FROM pg_constraint
    WHERE conrelid = 'public.categories'::regclass AND contype = 'c' AND pg_get_constraintdef(oid) LIKE '%kind%'
  LOOP
    EXECUTE format('ALTER TABLE public.categories DROP CONSTRAINT %I', c);
  END LOOP;
END $$;
ALTER TABLE public.categories ADD CONSTRAINT categories_kind_check CHECK (kind IN ('expense', 'income', 'transfer'));

-- The moment an account's opening_balance was true. Rows before it never change the balance. Null means created_at.
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS balance_at TIMESTAMPTZ;

CREATE OR REPLACE VIEW public.expense_details WITH (security_invoker = true) AS
SELECT
  e.id, e.book_id, e.amount, e.notes, e.tags, e.spent_at, e.created_at,
  c.name AS category,
  s.name AS source,
  m.name AS payment_mode
FROM public.expenses e
JOIN public.categories c ON c.id = e.category_id
LEFT JOIN public.sources s ON s.id = e.source_id
LEFT JOIN public.payment_modes m ON m.id = e.payment_mode_id
WHERE e.type = 'expense';

-- Same as schema.sql, plus type = 'expense' in both sums, so a salary never sends a budget alert.
CREATE OR REPLACE FUNCTION public.check_budget_alerts()
RETURNS void LANGUAGE plpgsql SECURITY DEFINER SET search_path = public AS $$
DECLARE
  d text := to_char(now() AT TIME ZONE 'Asia/Kolkata', 'YYYY-MM');
  r record;
  spent numeric;
BEGIN
  FOR r IN
    SELECT b.*, c.name AS cat_name FROM budgets b
    JOIN categories c ON c.id = b.category_id
    WHERE b.category_id IS NOT NULL
  LOOP
    SELECT coalesce(sum(amount), 0) INTO spent
    FROM expenses
    WHERE book_id = r.book_id
      AND category_id = r.category_id
      AND type = 'expense'
      AND to_char(spent_at AT TIME ZONE 'Asia/Kolkata', 'YYYY-MM') = d;

    IF spent >= (r.monthly_limit * r.alert_threshold_pct / 100.0)
      AND NOT EXISTS (
        SELECT 1 FROM notifications
        WHERE book_id = r.book_id AND type = 'category_budget'
          AND payload->>'category' = r.cat_name
          AND to_char(created_at AT TIME ZONE 'Asia/Kolkata', 'YYYY-MM') = d
      )
    THEN
      INSERT INTO notifications (book_id, type, payload) VALUES
        (r.book_id, 'category_budget', jsonb_build_object(
          'category', r.cat_name, 'spent', spent, 'limit', r.monthly_limit));
    END IF;
  END LOOP;

  FOR r IN SELECT * FROM budgets WHERE category_id IS NULL
  LOOP
    SELECT coalesce(sum(amount), 0) INTO spent
    FROM expenses
    WHERE book_id = r.book_id
      AND type = 'expense'
      AND to_char(spent_at AT TIME ZONE 'Asia/Kolkata', 'YYYY-MM') = d;

    IF spent >= (r.monthly_limit * r.alert_threshold_pct / 100.0)
      AND NOT EXISTS (
        SELECT 1 FROM notifications
        WHERE book_id = r.book_id AND type = 'overall_budget'
          AND to_char(created_at AT TIME ZONE 'Asia/Kolkata', 'YYYY-MM') = d
      )
    THEN
      INSERT INTO notifications (book_id, type, payload) VALUES
        (r.book_id, 'overall_budget', jsonb_build_object('spent', spent, 'limit', r.monthly_limit));
    END IF;
  END LOOP;
END $$;
