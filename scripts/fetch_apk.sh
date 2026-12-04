#!/data/data/com.termux/files/usr/bin/bash
set -euo pipefail

ARTIFACT_NAME="${1:-ZayNova-v1.6.0-debug}"
OUT_DIR="${2:-$HOME/storage/downloads/zaynova_apk}"
DEST_DIR="$HOME/storage/downloads"

mkdir -p "$OUT_DIR" "$DEST_DIR"

for attempt in 1 2 3; do
  echo "محاولة تنزيل الحزمة ($attempt/3)..."
  if gh run download -n "$ARTIFACT_NAME" -D "$OUT_DIR"; then
    mv -f "$OUT_DIR"/*.apk "$DEST_DIR/" 2>/dev/null || true
    rm -rf "$OUT_DIR"
    echo "✅ تم نقل ملف APK إلى مجلد التنزيلات:"
    ls -lh "$DEST_DIR"/*.apk
    exit 0
  fi
  sleep 4
done

echo "❌ تعذر إكمال التنزيل بعد 3 محاولات؛ تحقق من استقرار الشبكة ثم أعد المحاولة."
exit 1
