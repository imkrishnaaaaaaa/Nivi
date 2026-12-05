#!/usr/bin/env bash
# Uploads bank logos to the private "logos" bucket and marks each bank's row as having a logo.
# Run migration 006 first, so the banks table exists.
#
# Needs the project's admin key (Supabase: Project Settings, API Keys, service_role or a secret key).
# The key is asked for at a hidden prompt and never saved, so it stays out of files and shell history.
# It goes to curl through a pipe, not the command line, so other programs cannot read it.
#
# Usage: supabase/upload-bank-logos.sh FOLDER
# FOLDER holds one <key>.png per bank, where <key> is the bank's key in the banks table.
set -euo pipefail

URL="${NIVI_SUPABASE_URL:-https://isqvbtclykhixguxtlkd.supabase.co}" # override only for local tests
DIR="${1:?Give the folder that holds the <key>.png files}"
MAX=524288 # the bucket refuses files over 512 KB

read -rsp "Paste the admin key (hidden): " KEY
echo
[ -n "$KEY" ] || { echo "No key given."; exit 1; }

# A new-style secret key goes only in the apikey header. An old service_role key goes in both.
auth() {
  printf 'header = "apikey: %s"\n' "$KEY"
  case "$KEY" in sb_secret_*) ;; *) printf 'header = "Authorization: Bearer %s"\n' "$KEY" ;; esac
}

ok=0
bad=0
for f in "$DIR"/*.png; do
  [ -e "$f" ] || { echo "No .png files in $DIR"; exit 1; }
  k=$(basename "$f" .png)
  # Only plain lowercase names, matching the table's rule, so a stray file cannot land in the bucket.
  if [[ ! "$k" =~ ^[a-z0-9]+$ ]]; then echo "skip  $k: name must be lowercase letters and digits"; bad=$((bad + 1)); continue; fi
  if [ "$(wc -c < "$f")" -gt "$MAX" ]; then echo "skip  $k: over 512 KB"; bad=$((bad + 1)); continue; fi

  code=$(auth | curl -sS -K - -o /dev/null -w '%{http_code}' -X POST \
    -H "Content-Type: image/png" -H "x-upsert: true" \
    --data-binary @"$f" "$URL/storage/v1/object/logos/$k.png")
  if [ "$code" != 200 ]; then echo "fail  $k: upload answered $code"; bad=$((bad + 1)); continue; fi

  # The reply lists the rows changed. An empty list means no bank has this key.
  rows=$(auth | curl -sS -K - -X PATCH \
    -H "Content-Type: application/json" -H "Prefer: return=representation" \
    -d '{"has_logo":true}' "$URL/rest/v1/banks?key=eq.$k")
  if [ "$rows" = "[]" ]; then echo "warn  $k: uploaded, but no bank has this key"; bad=$((bad + 1)); continue; fi
  case "$rows" in \[*) ;; *) echo "fail  $k: uploaded, but the table update failed: $rows"; bad=$((bad + 1)); continue ;; esac

  echo "ok    $k"
  ok=$((ok + 1))
done

echo "Done: $ok uploaded, $bad skipped or failed."
[ "$bad" -eq 0 ]
