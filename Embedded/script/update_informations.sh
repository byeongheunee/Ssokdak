#!/usr/bin/env bash
set -euo pipefail
export PS4='+ ${BASH_SOURCE}:${LINENO}: '
trap 'echo "[ERR] at ${BASH_SOURCE}:${LINENO} (exit=$?)" >&2' ERR
[ "${DEBUG:-0}" = "1" ] && set -x

# ===== 설정 =====
DEVICE_SERIAL_NUMBER="${DEVICE_SERIAL_NUMBER:-leehong123}"
API_BASE_URL="${API_BASE_URL:-http://127.0.0.1:3000}"
CURL_TIMEOUT="${CURL_TIMEOUT:-30}"

# 저장 경로
INFO_FILE="/home/a103/Desktop/S13P11A103/AI/prompt/informations.txt"
WAKEWORD_FILE="/home/a103/Desktop/S13P11A103/AI/prompt/wakewords.txt"
TARGETWORD_FILE="/home/a103/Desktop/S13P11A103/AI/wordlists/target_words.txt"

# ===== 요청 URL =====
url="${API_BASE_URL}/api/device/descriptions?serial=${DEVICE_SERIAL_NUMBER}"
echo "[INFO] GET -> ${url}"

# ===== GET 요청 =====
TMP_JSON="$(mktemp)"
curl -sS --http1.1 -m "${CURL_TIMEOUT}" \
  -H "Connection: close" \
  -H "x-api-key: ${IOT_API_KEY:-dev-key-change-me}" \
  -X GET "$url" -o "$TMP_JSON"

echo "----------------------------------------"
echo "[DEBUG] 서버 응답 전체(JSON):"
cat "$TMP_JSON" | jq .
echo "----------------------------------------"

# ===== 파싱 및 저장 =====
info_val=$(jq -r '.informations // ""' "$TMP_JSON")
wake_val=$(jq -r '.wakewords // ""' "$TMP_JSON")
target_val=$(jq -r '.targetwords // ""' "$TMP_JSON")

# 파싱 결과 확인
echo "[DEBUG] 추출된 값:"
echo "information => $info_val"
echo "wakeword    => $wake_val"
echo "targetword  => $target_val"
echo "----------------------------------------"

# 파일 저장
echo "$info_val" > "$INFO_FILE"
echo "$wake_val" > "$WAKEWORD_FILE"
echo "$target_val" > "$TARGETWORD_FILE"

echo "[OK] Updated:"
echo " - $INFO_FILE"
echo " - $WAKEWORD_FILE"
echo " - $TARGETWORD_FILE"

rm -f "$TMP_JSON"

