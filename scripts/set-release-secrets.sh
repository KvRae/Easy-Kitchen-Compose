#!/usr/bin/env bash
# Gives GitHub Actions what it needs to build a signed release. Run it once, from the
# project folder that has local.properties:
#   bash scripts/set-release-secrets.sh ~/path/to/release-key.jks
# The password is asked for here and is not shown, saved on disk or passed as an argument.
set -euo pipefail

keystore=${1:?Usage: $0 path/to/release-key.jks}
[ -f local.properties ] || { echo "Run this from the project folder that has local.properties."; exit 1; }
read_setting() { sed -nE "s/^$1[[:space:]]*=[[:space:]]*//p" local.properties | tr -d '"\r' | tail -1; }
api_key=$(read_setting API_KEY)
base_url=$(read_setting BASE_URL)
[ -n "$api_key" ] && [ -n "$base_url" ] || { echo "API_KEY or BASE_URL is missing from local.properties."; exit 1; }

read -rsp "Keystore password: " password; echo
export password
details=$(LC_ALL=C keytool -list -v -keystore "$keystore" -storepass:env password) || { echo "Wrong password or not a keystore. Nothing was sent."; exit 1; }
alias=$(sed -n 's/^Alias name: //p' <<< "$details" | head -1)
echo "Key: $alias"
grep -m1 'SHA256:' <<< "$details"
grep -m1 'Valid from' <<< "$details"
read -rsp "Key password (press Enter if it is the same): " key_password; echo
read -rp "Save this key as secrets in $(gh repo view --json nameWithOwner -q .nameWithOwner)? [y/N] " answer
[ "$answer" = y ] || { echo "Nothing was sent."; exit 0; }

base64 -w0 "$keystore" | gh secret set PROD_KEYSTORE_BASE64
printf %s "$password" | gh secret set PROD_KEYSTORE_PASSWORD
printf %s "$alias" | gh secret set PROD_KEY_ALIAS
printf %s "${key_password:-$password}" | gh secret set PROD_KEY_PASSWORD
printf %s "$api_key" | gh secret set API_KEY
printf %s "$base_url" | gh secret set BASE_URL
echo "Done. The next merge to main publishes a signed release."
