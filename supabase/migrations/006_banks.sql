-- Migration 006: the list of banks and wallets the app offers when adding an account.
-- Keeping the list here means a new bank shows up in the app without a new app release.
-- Each row's key is also its logo file name in the private "logos" bucket (logos/<key>.png).
-- has_logo is set by the owner's upload script, so the phone only asks for logos that exist.
-- aliases are words matched inside an account's bank or account name. The longest match wins,
-- so "South Indian Bank" picks sib, not indian.
-- Colours and letters draw the badge when there is no logo.
-- Signed-in users can read. Nobody can write through the API; the upload script uses the admin key.
-- Safe to run twice: rows are updated, has_logo is kept.

CREATE TABLE IF NOT EXISTS public.banks (
  key TEXT PRIMARY KEY CHECK (key ~ '^[a-z0-9]+$'),
  name TEXT NOT NULL,
  kind TEXT NOT NULL CHECK (kind IN ('bank', 'small_finance', 'payments', 'foreign', 'cooperative', 'wallet')),
  color TEXT NOT NULL CHECK (color ~ '^#[0-9A-F]{6}$'),
  letters TEXT NOT NULL CHECK (length(letters) BETWEEN 1 AND 4),
  aliases TEXT[] NOT NULL,
  has_logo BOOLEAN NOT NULL DEFAULT false
);

ALTER TABLE public.banks ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Signed-in users read banks" ON public.banks;
CREATE POLICY "Signed-in users read banks" ON public.banks
  FOR SELECT TO authenticated
  USING (true);

INSERT INTO public.banks (key, name, kind, color, letters, aliases) VALUES
  ('sbi', 'State Bank of India', 'bank', '#22409A', 'SBI', ARRAY['sbi', 'state bank']),
  ('bob', 'Bank of Baroda', 'bank', '#F15A22', 'BOB', ARRAY['bank of baroda', 'bob']),
  ('pnb', 'Punjab National Bank', 'bank', '#A20A3A', 'PNB', ARRAY['pnb', 'punjab national']),
  ('canara', 'Canara Bank', 'bank', '#0072BC', 'CA', ARRAY['canara']),
  ('union', 'Union Bank of India', 'bank', '#E31E24', 'UB', ARRAY['union bank']),
  ('boi', 'Bank of India', 'bank', '#F26522', 'BOI', ARRAY['bank of india', 'boi']),
  ('indian', 'Indian Bank', 'bank', '#0E4C92', 'IB', ARRAY['indian bank']),
  ('central', 'Central Bank of India', 'bank', '#C8102E', 'CBI', ARRAY['central bank']),
  ('iob', 'Indian Overseas Bank', 'bank', '#0033A0', 'IOB', ARRAY['indian overseas', 'iob']),
  ('uco', 'UCO Bank', 'bank', '#0A4DA2', 'UCO', ARRAY['uco bank']),
  ('mahabank', 'Bank of Maharashtra', 'bank', '#1A4D9C', 'BOM', ARRAY['bank of maharashtra', 'mahabank']),
  ('psb', 'Punjab & Sind Bank', 'bank', '#00843D', 'PSB', ARRAY['punjab & sind', 'punjab and sind']),
  ('hdfc', 'HDFC Bank', 'bank', '#004C8F', 'HD', ARRAY['hdfc']),
  ('icici', 'ICICI Bank', 'bank', '#AE282E', 'IC', ARRAY['icici']),
  ('axis', 'Axis Bank', 'bank', '#97144D', 'AX', ARRAY['axis']),
  ('kotak', 'Kotak Mahindra Bank', 'bank', '#ED1C24', 'KO', ARRAY['kotak']),
  ('indusind', 'IndusInd Bank', 'bank', '#8B1A1A', 'IN', ARRAY['indusind']),
  ('yes', 'Yes Bank', 'bank', '#0060AE', 'YES', ARRAY['yes bank']),
  ('idfc', 'IDFC FIRST Bank', 'bank', '#9C1D26', 'ID', ARRAY['idfc']),
  ('federal', 'Federal Bank', 'bank', '#004B8D', 'FE', ARRAY['federal']),
  ('rbl', 'RBL Bank', 'bank', '#21409A', 'RBL', ARRAY['rbl']),
  ('idbi', 'IDBI Bank', 'bank', '#00836C', 'IDBI', ARRAY['idbi']),
  ('bandhan', 'Bandhan Bank', 'bank', '#E83820', 'BA', ARRAY['bandhan']),
  ('sib', 'South Indian Bank', 'bank', '#C8102E', 'SIB', ARRAY['south indian']),
  ('kvb', 'Karur Vysya Bank', 'bank', '#00703C', 'KVB', ARRAY['karur vysya', 'kvb']),
  ('cub', 'City Union Bank', 'bank', '#0B3B8C', 'CUB', ARRAY['city union']),
  ('ktk', 'Karnataka Bank', 'bank', '#902088', 'KBL', ARRAY['karnataka bank']),
  ('tmb', 'Tamilnad Mercantile Bank', 'bank', '#183888', 'TMB', ARRAY['tamilnad mercantile', 'tmb']),
  ('dcb', 'DCB Bank', 'bank', '#184098', 'DCB', ARRAY['dcb']),
  ('csb', 'CSB Bank', 'bank', '#006B54', 'CSB', ARRAY['csb bank']),
  ('dhan', 'Dhanlaxmi Bank', 'bank', '#500058', 'DB', ARRAY['dhanlaxmi']),
  ('jk', 'Jammu & Kashmir Bank', 'bank', '#0090D0', 'JK', ARRAY['j&k bank', 'jk bank', 'jammu']),
  ('nainital', 'Nainital Bank', 'bank', '#8B2332', 'NB', ARRAY['nainital']),
  ('au', 'AU Small Finance Bank', 'small_finance', '#6D2077', 'AU', ARRAY['au small', 'au bank']),
  ('equitas', 'Equitas Small Finance Bank', 'small_finance', '#184088', 'EQ', ARRAY['equitas']),
  ('ujjivan', 'Ujjivan Small Finance Bank', 'small_finance', '#008070', 'UJ', ARRAY['ujjivan']),
  ('jana', 'Jana Small Finance Bank', 'small_finance', '#D81078', 'JA', ARRAY['jana small', 'jana bank']),
  ('suryoday', 'Suryoday Small Finance Bank', 'small_finance', '#F58220', 'SU', ARRAY['suryoday']),
  ('esaf', 'ESAF Small Finance Bank', 'small_finance', '#0D6E3F', 'ES', ARRAY['esaf']),
  ('utkarsh', 'Utkarsh Small Finance Bank', 'small_finance', '#5810A0', 'UT', ARRAY['utkarsh']),
  ('capital', 'Capital Small Finance Bank', 'small_finance', '#E84040', 'CAP', ARRAY['capital small', 'capital bank']),
  ('slice', 'slice Small Finance Bank', 'small_finance', '#D008D0', 'SL', ARRAY['slice', 'north east small']),
  ('unity', 'Unity Small Finance Bank', 'small_finance', '#F8C038', 'UN', ARRAY['unity small', 'unity bank']),
  ('shivalik', 'Shivalik Small Finance Bank', 'small_finance', '#0057A8', 'SH', ARRAY['shivalik']),
  ('airtel', 'Airtel Payments Bank', 'payments', '#E40000', 'AT', ARRAY['airtel']),
  ('ippb', 'India Post Payments Bank', 'payments', '#B5121B', 'IPPB', ARRAY['ippb', 'india post']),
  ('fino', 'Fino Payments Bank', 'payments', '#0F4C81', 'FI', ARRAY['fino']),
  ('jio', 'Jio Payments Bank', 'payments', '#0F3CC9', 'JIO', ARRAY['jio payments', 'jio']),
  ('nsdl', 'NSDL Payments Bank', 'payments', '#D89810', 'NS', ARRAY['nsdl']),
  ('sc', 'Standard Chartered', 'foreign', '#0072AA', 'SC', ARRAY['standard chartered', 'stanchart']),
  ('hsbc', 'HSBC India', 'foreign', '#DB0011', 'HS', ARRAY['hsbc']),
  ('dbs', 'DBS Bank India', 'foreign', '#E1001A', 'DBS', ARRAY['dbs']),
  ('db', 'Deutsche Bank', 'foreign', '#0018A8', 'DB', ARRAY['deutsche']),
  ('saraswat', 'Saraswat Bank', 'cooperative', '#E35205', 'SA', ARRAY['saraswat']),
  ('cosmos', 'Cosmos Bank', 'cooperative', '#0098D8', 'CO', ARRAY['cosmos']),
  ('svc', 'SVC Bank', 'cooperative', '#00A8E8', 'SVC', ARRAY['svc bank']),
  ('paytm', 'Paytm', 'wallet', '#00BAF2', 'PT', ARRAY['paytm']),
  ('phonepe', 'PhonePe', 'wallet', '#5F259F', 'PE', ARRAY['phonepe']),
  ('amazon', 'Amazon Pay', 'wallet', '#FF9900', 'AP', ARRAY['amazon']),
  ('gpay', 'Google Pay', 'wallet', '#4285F4', 'G', ARRAY['gpay', 'google pay']),
  ('mobikwik', 'MobiKwik', 'wallet', '#232C65', 'MK', ARRAY['mobikwik']),
  ('onecard', 'OneCard', 'wallet', '#111111', '1C', ARRAY['onecard']),
  ('jupiter', 'Jupiter', 'wallet', '#F87868', 'JU', ARRAY['jupiter'])
ON CONFLICT (key) DO UPDATE SET
  name = EXCLUDED.name,
  kind = EXCLUDED.kind,
  color = EXCLUDED.color,
  letters = EXCLUDED.letters,
  aliases = EXCLUDED.aliases;
