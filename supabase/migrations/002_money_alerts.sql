-- Migration 002: account details, credit scores, bell notifications, per-book settings.
-- Needs 001 first. Additive only. Safe to run twice. Naming rules are at the top of 001.

-- Account details typed by the owner. Cards keep only the last 4 digits in account_number.
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS bank_name TEXT;
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS account_number TEXT;
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS ifsc TEXT;
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS branch TEXT;
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS customer_id TEXT;
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS account_holder TEXT;
-- Used by SMS capture to tell the owner's own accounts apart (transfers, 13.11 in PRD_PLAN.md).
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS upi_ids TEXT[] NOT NULL DEFAULT '{}';
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS card_last4 TEXT[] NOT NULL DEFAULT '{}';
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS credit_limit NUMERIC(12,2) CHECK (credit_limit >= 0);
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS bill_day SMALLINT CHECK (bill_day BETWEEN 1 AND 31);
ALTER TABLE public.accounts ADD COLUMN IF NOT EXISTS due_day SMALLINT CHECK (due_day BETWEEN 1 AND 31);

-- Credit score history, typed in by the owner (bureaus have no free API for people).
CREATE TABLE IF NOT EXISTS public.credit_scores (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  book_id UUID NOT NULL REFERENCES public.books(id) ON DELETE CASCADE,
  score SMALLINT NOT NULL CHECK (score BETWEEN 300 AND 900),
  bureau TEXT NOT NULL DEFAULT 'CIBIL',
  checked_at TIMESTAMPTZ NOT NULL,
  note TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS credit_scores_book_id_checked_at_idx ON public.credit_scores (book_id, checked_at DESC);
CREATE INDEX IF NOT EXISTS credit_scores_book_id_updated_at_idx ON public.credit_scores (book_id, updated_at);

-- The bell list. The table exists from schema.sql; the phone also needs a title and body.
ALTER TABLE public.notifications ADD COLUMN IF NOT EXISTS title TEXT NOT NULL DEFAULT '';
ALTER TABLE public.notifications ADD COLUMN IF NOT EXISTS body TEXT NOT NULL DEFAULT '';
ALTER TABLE public.notifications ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE public.notifications ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
CREATE INDEX IF NOT EXISTS notifications_book_id_updated_at_idx ON public.notifications (book_id, updated_at);

-- Small per-book preferences, such as the credit score reminder day.
-- "key" and "value" are not reserved words in Postgres, so they need no quotes.
CREATE TABLE IF NOT EXISTS public.book_settings (
  book_id UUID NOT NULL REFERENCES public.books(id) ON DELETE CASCADE,
  key TEXT NOT NULL,
  value TEXT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  PRIMARY KEY (book_id, key)
);

DO $$
DECLARE t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY['credit_scores', 'notifications', 'book_settings']
  LOOP
    EXECUTE format('DROP TRIGGER IF EXISTS %1$s_touch ON public.%1$s', t);
    EXECUTE format('CREATE TRIGGER %1$s_touch BEFORE UPDATE ON public.%1$s FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at()', t);
  END LOOP;
END $$;

ALTER TABLE public.credit_scores ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.book_settings ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS credit_scores_owner ON public.credit_scores;
CREATE POLICY credit_scores_owner ON public.credit_scores FOR ALL USING (public.owns_book(book_id)) WITH CHECK (public.owns_book(book_id));
DROP POLICY IF EXISTS book_settings_owner ON public.book_settings;
CREATE POLICY book_settings_owner ON public.book_settings FOR ALL USING (public.owns_book(book_id)) WITH CHECK (public.owns_book(book_id));
