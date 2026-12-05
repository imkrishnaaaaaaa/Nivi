-- Migration 001: accounts, capture events, and sync columns for the native app.
-- Additive only: no existing row is changed or removed. Safe to run twice.
--
-- Naming rules for every RupiBook migration:
-- - Tables are plural snake_case (accounts, credit_scores). Columns are snake_case.
-- - A link to another table is <singular>_id (account_id, holding_id).
-- - Moments are timestamptz named *_at. Calendar dates are date named *_on.
-- - Money is numeric(12,2) in rupees. The phone converts to paise in one place.
-- - Fixed value lists are lowercase text with a CHECK (type in ('bank', 'wallet')).
-- - Every synced table has id, book_id, created_at, updated_at, deleted_at,
--   a touch trigger for updated_at, a (book_id, updated_at) index, and an owner-only RLS policy.
-- - Index names are <table>_<columns>_idx.

-- Accounts: bank accounts, credit cards, wallets, cash. Type names match the app.
CREATE TABLE IF NOT EXISTS public.accounts (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  book_id UUID NOT NULL REFERENCES public.books(id) ON DELETE CASCADE,
  name TEXT NOT NULL,
  type TEXT NOT NULL CHECK (type IN ('cash', 'bank', 'credit_card', 'wallet', 'investment', 'loan', 'other')),
  currency TEXT NOT NULL DEFAULT 'INR',
  opening_balance NUMERIC(12,2) NOT NULL DEFAULT 0,
  archived BOOLEAN NOT NULL DEFAULT FALSE,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMPTZ
);
-- Unique among live rows only, so a deleted "HDFC Savings" can be added again.
CREATE UNIQUE INDEX IF NOT EXISTS accounts_book_id_name_idx ON public.accounts (book_id, name) WHERE deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS accounts_book_id_updated_at_idx ON public.accounts (book_id, updated_at);

-- Expenses: money type, the account it moved through, and soft delete.
-- expense: money out to someone else. income: money in. transfer: between the owner's own accounts.
ALTER TABLE public.expenses ADD COLUMN IF NOT EXISTS type TEXT NOT NULL DEFAULT 'expense' CHECK (type IN ('expense', 'income', 'transfer'));
-- Deleting an account keeps its expenses and clears the link, the same rule the phone uses.
ALTER TABLE public.expenses ADD COLUMN IF NOT EXISTS account_id UUID REFERENCES public.accounts(id) ON DELETE SET NULL;
ALTER TABLE public.expenses ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
CREATE INDEX IF NOT EXISTS expenses_book_id_updated_at_idx ON public.expenses (book_id, updated_at DESC);
CREATE INDEX IF NOT EXISTS expenses_account_id_idx ON public.expenses (account_id) WHERE account_id IS NOT NULL;

-- Capture events: messages the phone parsed but the owner has not confirmed yet.
CREATE TABLE IF NOT EXISTS public.capture_events (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  book_id UUID NOT NULL REFERENCES public.books(id) ON DELETE CASCADE,
  channel TEXT NOT NULL CHECK (channel IN ('sms', 'notification', 'share', 'ocr', 'email', 'manual')),
  sender TEXT,
  raw_text TEXT,  -- stays on the phone for privacy, so usually null here
  parsed JSONB NOT NULL DEFAULT '{}',  -- amount, merchant, date, direction, account hint
  confidence REAL NOT NULL DEFAULT 0 CHECK (confidence BETWEEN 0 AND 1),
  status TEXT NOT NULL DEFAULT 'pending' CHECK (status IN ('pending', 'confirmed', 'rejected', 'duplicate')),
  note TEXT NOT NULL DEFAULT '',  -- the owner's answer when the app had to ask
  dedup_hash TEXT NOT NULL,
  reviewed_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX IF NOT EXISTS capture_events_book_id_dedup_hash_idx ON public.capture_events (book_id, dedup_hash);
CREATE INDEX IF NOT EXISTS capture_events_book_id_status_created_at_idx ON public.capture_events (book_id, status, created_at DESC);
CREATE INDEX IF NOT EXISTS capture_events_book_id_updated_at_idx ON public.capture_events (book_id, updated_at);

-- Sync columns on tables that were missing them.
ALTER TABLE public.categories ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE public.categories ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
ALTER TABLE public.sources ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE public.sources ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
ALTER TABLE public.payment_modes ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE public.payment_modes ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
ALTER TABLE public.budgets ADD COLUMN IF NOT EXISTS updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW();
ALTER TABLE public.budgets ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
ALTER TABLE public.autopay ADD COLUMN IF NOT EXISTS deleted_at TIMESTAMPTZ;
CREATE INDEX IF NOT EXISTS categories_book_id_updated_at_idx ON public.categories (book_id, updated_at);
CREATE INDEX IF NOT EXISTS sources_book_id_updated_at_idx ON public.sources (book_id, updated_at);
CREATE INDEX IF NOT EXISTS payment_modes_book_id_updated_at_idx ON public.payment_modes (book_id, updated_at);
CREATE INDEX IF NOT EXISTS budgets_book_id_updated_at_idx ON public.budgets (book_id, updated_at);
CREATE INDEX IF NOT EXISTS autopay_book_id_updated_at_idx ON public.autopay (book_id, updated_at);

-- Keeps updated_at right on every edit, from the phone or the web app.
CREATE OR REPLACE FUNCTION public.touch_updated_at() RETURNS TRIGGER AS $$
BEGIN
  NEW.updated_at := NOW();
  RETURN NEW;
END;
$$ LANGUAGE plpgsql;

DO $$
DECLARE t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY['accounts', 'capture_events', 'categories', 'sources', 'payment_modes', 'budgets']
  LOOP
    EXECUTE format('DROP TRIGGER IF EXISTS %1$s_touch ON public.%1$s', t);
    EXECUTE format('CREATE TRIGGER %1$s_touch BEFORE UPDATE ON public.%1$s FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at()', t);
  END LOOP;
END $$;

-- Row Level Security: each owner sees only their own book's rows.
ALTER TABLE public.accounts ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.capture_events ENABLE ROW LEVEL SECURITY;
DROP POLICY IF EXISTS accounts_owner ON public.accounts;
CREATE POLICY accounts_owner ON public.accounts FOR ALL USING (public.owns_book(book_id)) WITH CHECK (public.owns_book(book_id));
DROP POLICY IF EXISTS capture_events_owner ON public.capture_events;
CREATE POLICY capture_events_owner ON public.capture_events FOR ALL USING (public.owns_book(book_id)) WITH CHECK (public.owns_book(book_id));
