#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

OP="${1:-}"
PASS="${2:-}"
SRC="data/core/zaynova_pack.json"
ENC="data/core/zaynova_pack.enc"
DEC="data/core/zaynova_pack.dec.json"

if [ -z "$OP" ] || [ -z "$PASS" ]; then
  echo "الاستخدام: ./scripts/vault.sh <enc|dec> <كلمة_المرور>"
  exit 1
fi

case "$OP" in
  enc)
    openssl enc -aes-256-cbc -salt -pbkdf2 -iter 100000 \
      -in "$SRC" -out "$ENC" -pass "pass:$PASS"
    sha256sum "$ENC" > "$ENC.sha256"
    echo "✅ تم تشفير البيانات -> $ENC"
    ;;
  dec)
    openssl enc -d -aes-256-cbc -pbkdf2 -iter 100000 \
      -in "$ENC" -out "$DEC" -pass "pass:$PASS"
    echo "✅ تم فك التشفير -> $DEC"
    ;;
  *)
    echo "❌ خيار غير صحيح: $OP"
    exit 1
    ;;
esac
