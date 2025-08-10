#!/usr/bin/env bash
set -euo pipefail

# ===== 설정 =====
BASE_DIR="/home/a103/Desktop/S13P11A103/AI/chat_logs"
DATE="${1:-$(date +%Y%m%d)}"                 # 인자 미지정 시 오늘자
DAY_DIR="${BASE_DIR}/${DATE}"

DEVICE_SERIAL_NUMBER="${DEVICE_SERIAL_NUMBER:-A103-DEV-001}"
API_BASE_URL="${API_BASE_URL:-http://127.0.0.1:3000}"   # 예: http://api.example.com
IOT_API_KEY="${IOT_API_KEY:-dev-key-change-me}"

CURL_TIMEOUT="${CURL_TIMEOUT:-30}"

LOG_FILE="/home/a103/Desktop/log/iot_conversation_sender.log"
LOCK_FILE="/home/a103/Desktop/log/send_conversations.lock"

# ===== 선행 체크 =====
if ! command -v jq >/dev/null 2>&1; then
  echo "$(date '+%F %T') [ERROR] jq not found. Install: sudo apt-get install -y jq" | tee -a "$LOG_FILE"
  exit 1
fi

if [ ! -d "$DAY_DIR" ]; then
  echo "$(date '+%F %T') [INFO] No directory for ${DATE}: ${DAY_DIR}" | tee -a "$LOG_FILE"
  exit 0
fi

SENT_MARK="${DAY_DIR}/.sent"
if [ -f "$SENT_MARK" ]; then
  echo "$(date '+%F %T') [INFO] Already sent: ${DAY_DIR} (marker exists)" | tee -a "$LOG_FILE"
  exit 0
fi

exec 9>"$LOCK_FILE"
if ! flock -n 9; then
  echo "$(date '+%F %T') [INFO] Another instance is running. Exit." | tee -a "$LOG_FILE"
  exit 0
fi

TMPDIR="$(mktemp -d)"
trap 'rm -rf "$TMPDIR"' EXIT

CHAT_OBJ="${TMPDIR}/chat_logs_obj.json"
CRIT_ARR="${TMPDIR}/critical_segments_arr.json"
EMOTION_FILE_JSON="${TMPDIR}/emotion.json"
PAYLOAD="${TMPDIR}/payload.json"
RESP_BODY="${TMPDIR}/resp.json"

echo '{}' > "$CHAT_OBJ"

# ===== chat_*.json → chat_logs 객체 =====
shopt -s nullglob
CHAT_FILES=("${DAY_DIR}"/chat_*.json)
for f in "${CHAT_FILES[@]}"; do
  base="$(basename "$f")"
  # ⛔ chat_history.json은 건너뛴다
  if [ "$base" = "chat_history.json" ]; then
    echo "$(date '+%F %T') [INFO] Skip chat_history.json" >> "$LOG_FILE"
    continue
  fi

  key="$(basename "$f" .json)"  # 예: chat_20250728_160000_160111
  if ! jq -e 'type == "array"' "$f" >/dev/null 2>&1; then
    echo "$(date '+%F %T') [WARN] Skip invalid chat file: $f" | tee -a "$LOG_FILE"
    continue
  fi
  jq --arg k "$key" --slurpfile v "$f" '. + {($k): $v[0]}' "$CHAT_OBJ" > "${CHAT_OBJ}.tmp" \
    && mv "${CHAT_OBJ}.tmp" "$CHAT_OBJ"
done

# ===== critical_segments_*.json → 배열 병합 =====
CRIT_FILES=("${DAY_DIR}"/critical_segments_*.json)
if [ "${#CRIT_FILES[@]}" -gt 0 ]; then
  jq -s '[ .[] | .[] ]' "${CRIT_FILES[@]}" > "$CRIT_ARR"
else
  echo "[]" > "$CRIT_ARR"
fi

# ===== emotion_*.json 읽기 =====
EMOTION_FILES=("${DAY_DIR}"/emotion_*.json)
if [ "${#EMOTION_FILES[@]}" -gt 0 ]; then
  # 가장 최근 파일 1개만 사용
  latest_emotion_file="$(ls -t "${EMOTION_FILES[@]}" | head -n 1)"
  if jq -e 'type == "object"' "$latest_emotion_file" >/dev/null 2>&1; then
    cp "$latest_emotion_file" "$EMOTION_FILE_JSON"
  else
    echo "{}" > "$EMOTION_FILE_JSON"
  fi
else
  echo "{}" > "$EMOTION_FILE_JSON"
fi

# ===== payload 구성 =====
jq -s '{
  chat_logs: (.[0]),
  critical_segments: (.[1]),
  emotion: (.[2])
}' "$CHAT_OBJ" "$CRIT_ARR" "$EMOTION_FILE_JSON" > "$PAYLOAD"

# ===== 전송 전 유효성 =====
CHAT_COUNT="$(jq '(.chat_logs | keys | length) // 0' "$PAYLOAD")"
CRIT_COUNT="$(jq '(.critical_segments | length) // 0' "$PAYLOAD")"

if [ "$CHAT_COUNT" -eq 0 ] && [ "$CRIT_COUNT" -eq 0 ]; then
  echo "$(date '+%F %T') [INFO] Nothing to send for ${DATE}" | tee -a "$LOG_FILE"
  exit 0
fi

# ===== POST 요청 =====
URL="${API_BASE_URL}/api/device/conversation?serial=${DEVICE_SERIAL_NUMBER}"
HTTP_CODE="$(
  curl -sS -m "$CURL_TIMEOUT" -w '%{http_code}' -o "$RESP_BODY" \
    -H 'Content-Type: application/json' \
    -H "x-api-key: ${IOT_API_KEY}" \
    -X POST "$URL" \
    --data-binary @"$PAYLOAD"
)"

if [[ "$HTTP_CODE" =~ ^2 ]]; then
  echo "$(date '+%F %T') [OK] Sent ${DATE} chats=${CHAT_COUNT} criticals=${CRIT_COUNT}" | tee -a "$LOG_FILE"
  touch "$SENT_MARK"
else
  echo "$(date '+%F %T') [ERROR] HTTP ${HTTP_CODE} while sending ${DATE}" | tee -a "$LOG_FILE"
  echo "$(date '+%F %T') [ERROR] Response: $(cat "$RESP_BODY")" | tee -a "$LOG_FILE"
  exit 1
fi

