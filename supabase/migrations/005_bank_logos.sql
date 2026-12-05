-- Migration 005: a private bucket for bank logos.
-- The logos are the banks' trademarks, so they stay out of this public repo. The owner uploads
-- them as logos/<name>.png, one per bank. The names are the logo names in the app's BankBadge.kt.
-- The phone fetches each missing logo after sign in and keeps it, so this is read rarely.
-- Only signed-in users can read. Nobody can write through the API: uploads go through the dashboard.
-- Safe to run twice.

INSERT INTO storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
VALUES ('logos', 'logos', false, 524288, ARRAY['image/png'])
ON CONFLICT (id) DO NOTHING;

DROP POLICY IF EXISTS "Signed-in users read bank logos" ON storage.objects;
CREATE POLICY "Signed-in users read bank logos" ON storage.objects
  FOR SELECT TO authenticated
  USING (bucket_id = 'logos');
