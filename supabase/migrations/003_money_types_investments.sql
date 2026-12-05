-- Migration 003: money types, investments, and what the app learns from SMS.
-- Needs 001 and 002 first. Additive only. Safe to run twice. Naming rules are at the top of 001.
-- Design notes are in PRD_PLAN.md 13.8 (investments), 13.11 (money types) and 13.12 (rules).

-- Categories say whether they are for spending or for income (Salary, Interest, Refund).
ALTER TABLE public.categories ADD COLUMN IF NOT EXISTS kind TEXT NOT NULL DEFAULT 'expense' CHECK (kind IN ('expense', 'income'));

-- Investments: SIPs, FDs, RDs, bonds and more. One table for all, because their terms differ a lot.
-- terms is JSON with a "version" field. The app reads it into one Kotlin class per type.
CREATE TABLE IF NOT EXISTS public.holdings (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  book_id UUID NOT NULL REFERENCES public.books(id) ON DELETE CASCADE,
  type TEXT NOT NULL CHECK (type IN ('mutual_fund', 'fd', 'rd', 'bond', 'stock', 'ppf', 'nps', 'gold', 'other')),
  name TEXT NOT NULL,
  institution TEXT,  -- bank, fund house, issuer, or the platform like Stable Money
  reference TEXT,    -- folio, FD number or ISIN, used to match SMS
  account_id UUID REFERENCES public.accounts(id) ON DELETE SET NULL,  -- where money comes from and payouts go
  status TEXT NOT NULL DEFAULT 'active' CHECK (status IN ('active', 'matured', 'closed')),
  terms JSONB NOT NULL DEFAULT '{}',
  notes TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS holdings_book_id_updated_at_idx ON public.holdings (book_id, updated_at);
CREATE INDEX IF NOT EXISTS holdings_book_id_reference_idx ON public.holdings (book_id, reference) WHERE reference IS NOT NULL;

-- Real money events on a holding. Projected payouts are computed from terms, never stored.
CREATE TABLE IF NOT EXISTS public.holding_transactions (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  book_id UUID NOT NULL REFERENCES public.books(id) ON DELETE CASCADE,
  holding_id UUID NOT NULL REFERENCES public.holdings(id) ON DELETE CASCADE,
  type TEXT NOT NULL CHECK (type IN ('invest', 'sip_instalment', 'interest_payout', 'coupon', 'principal_return', 'redemption', 'fee', 'tds', 'value_update')),
  occurred_on DATE NOT NULL,
  amount NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
  units NUMERIC(18,6),  -- mutual fund units, 6 decimals like fund statements
  price NUMERIC(14,4),  -- NAV or price per unit
  channel TEXT NOT NULL DEFAULT 'manual' CHECK (channel IN ('manual', 'sms', 'import')),
  capture_event_id UUID REFERENCES public.capture_events(id) ON DELETE SET NULL,
  expense_id UUID REFERENCES public.expenses(id) ON DELETE SET NULL,  -- the bank debit for this money, when there is one
  note TEXT NOT NULL DEFAULT '',
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS holding_transactions_holding_id_occurred_on_idx ON public.holding_transactions (holding_id, occurred_on DESC);
CREATE INDEX IF NOT EXISTS holding_transactions_book_id_updated_at_idx ON public.holding_transactions (book_id, updated_at);

-- Expenses: transfers, investment payments, and the "app was not sure" flag.
-- A transfer uses account_id as "from" and to_account_id as "to". It is never counted as spend.
ALTER TABLE public.expenses ADD COLUMN IF NOT EXISTS to_account_id UUID REFERENCES public.accounts(id) ON DELETE SET NULL;
-- An SIP or FD payment is an expense and also points at its holding (counted once in net worth).
ALTER TABLE public.expenses ADD COLUMN IF NOT EXISTS holding_id UUID REFERENCES public.holdings(id) ON DELETE SET NULL;
ALTER TABLE public.expenses ADD COLUMN IF NOT EXISTS capture_event_id UUID REFERENCES public.capture_events(id) ON DELETE SET NULL;
ALTER TABLE public.expenses ADD COLUMN IF NOT EXISTS needs_review BOOLEAN NOT NULL DEFAULT FALSE;
ALTER TABLE public.expenses ADD COLUMN IF NOT EXISTS review_reason TEXT;  -- the question shown, like "Is this your own account?"
CREATE INDEX IF NOT EXISTS expenses_holding_id_idx ON public.expenses (holding_id) WHERE holding_id IS NOT NULL;
CREATE INDEX IF NOT EXISTS expenses_book_id_needs_review_idx ON public.expenses (book_id) WHERE needs_review;

-- What the owner taught the app about a message format, checked before the built-in rules.
CREATE TABLE IF NOT EXISTS public.parse_rules (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  book_id UUID NOT NULL REFERENCES public.books(id) ON DELETE CASCADE,
  sender_pattern TEXT NOT NULL,  -- like *HDFCBK
  body_pattern TEXT NOT NULL,    -- the message with numbers and names turned into placeholders
  direction TEXT CHECK (direction IN ('debit', 'credit')),
  type TEXT CHECK (type IN ('expense', 'income', 'transfer')),
  account_id UUID REFERENCES public.accounts(id) ON DELETE SET NULL,
  payment_mode_id UUID REFERENCES public.payment_modes(id) ON DELETE SET NULL,
  category_id UUID REFERENCES public.categories(id) ON DELETE SET NULL,
  created_from_capture_id UUID REFERENCES public.capture_events(id) ON DELETE SET NULL,
  hit_count INT NOT NULL DEFAULT 0,
  last_used_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMPTZ
);
CREATE INDEX IF NOT EXISTS parse_rules_book_id_updated_at_idx ON public.parse_rules (book_id, updated_at);

-- "Swiggy is Food, Online": saved when the owner changes the category of a captured expense.
CREATE TABLE IF NOT EXISTS public.merchant_rules (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  book_id UUID NOT NULL REFERENCES public.books(id) ON DELETE CASCADE,
  merchant_pattern TEXT NOT NULL,  -- normalised merchant name
  type TEXT CHECK (type IN ('expense', 'income', 'transfer')),
  category_id UUID REFERENCES public.categories(id) ON DELETE SET NULL,
  source_id UUID REFERENCES public.sources(id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX IF NOT EXISTS merchant_rules_book_id_merchant_pattern_idx ON public.merchant_rules (book_id, merchant_pattern) WHERE deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS merchant_rules_book_id_updated_at_idx ON public.merchant_rules (book_id, updated_at);

-- Which SMS senders and notification apps the capture helper listens to, each on or off.
CREATE TABLE IF NOT EXISTS public.capture_sources (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  book_id UUID NOT NULL REFERENCES public.books(id) ON DELETE CASCADE,
  channel TEXT NOT NULL CHECK (channel IN ('sms', 'notification', 'email')),
  pattern TEXT NOT NULL,  -- SMS sender like *HDFCBK, an app package, or an email address
  enabled BOOLEAN NOT NULL DEFAULT TRUE,
  account_id UUID REFERENCES public.accounts(id) ON DELETE SET NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT NOW(),
  deleted_at TIMESTAMPTZ
);
CREATE UNIQUE INDEX IF NOT EXISTS capture_sources_book_id_channel_pattern_idx ON public.capture_sources (book_id, channel, pattern) WHERE deleted_at IS NULL;
CREATE INDEX IF NOT EXISTS capture_sources_book_id_updated_at_idx ON public.capture_sources (book_id, updated_at);

DO $$
DECLARE t TEXT;
BEGIN
  FOREACH t IN ARRAY ARRAY['holdings', 'holding_transactions', 'parse_rules', 'merchant_rules', 'capture_sources']
  LOOP
    EXECUTE format('ALTER TABLE public.%1$s ENABLE ROW LEVEL SECURITY', t);
    EXECUTE format('DROP POLICY IF EXISTS %1$s_owner ON public.%1$s', t);
    EXECUTE format('CREATE POLICY %1$s_owner ON public.%1$s FOR ALL USING (public.owns_book(book_id)) WITH CHECK (public.owns_book(book_id))', t);
    EXECUTE format('DROP TRIGGER IF EXISTS %1$s_touch ON public.%1$s', t);
    EXECUTE format('CREATE TRIGGER %1$s_touch BEFORE UPDATE ON public.%1$s FOR EACH ROW EXECUTE FUNCTION public.touch_updated_at()', t);
  END LOOP;
END $$;
