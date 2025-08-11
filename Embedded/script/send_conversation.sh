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

# 락
mkdir -p "$(dirname "$LOCK_FILE")" "$(dirname "$LOG_FILE")"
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

# ===== 유틸: 파일을 배열로 정규화 =====
normalize_to_array() {
  local src="$1"
  local out="$2"

  # 1) 단일 JSON 파싱 시도
  if jq -e . "$src" >/dev/null 2>&1; then
    # 배열/객체/그 외 → 규칙대로 배열화
    if jq -e 'type=="array"' "$src" >/dev/null 2>&1; then
      # 최상위가 배열이면 그대로
      cp "$src" "$out"
      return 0
    fi

    # 객체면 .chat 우선, 없으면 [객체]
    if jq -e 'type=="object"' "$src" >/dev/null 2>&1; then
      if jq -e '(.chat? | type)=="array"' "$src" >/dev/null 2>&1; then
        jq '.chat' "$src" > "$out"
        return 0
      else
        jq '[.]' "$src" > "$out"
        return 0
      fi
    fi

    # 그 외(문자열/숫자/불리언/null) → 1원소 배열
    jq '[.]' "$src" > "$out"
    return 0
  fi

  # 2) 단일 JSON 파싱 실패 → NDJSON 가정: 전부 슬러프 배열
  if jq -s '.' "$src" > "$out" 2>/dev/null; then
    # 혹시 비어 있다면 []로 보정
    if ! jq -e 'type=="array"' "$out" >/dev/null 2>&1; then
      echo "[]" > "$out"
    fi
    return 0
  fi

  return 1
}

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
  norm="${TMPDIR}/${key}.norm.json"

  if ! normalize_to_array "$f" "$norm"; then
    echo "$(date '+%F %T') [WARN] Skip invalid chat file (parse/normalize failed): $f" | tee -a "$LOG_FILE"
    continue
  fi

  # 최종적으로 배열인지 확인
  if ! jq -e 'type=="array"' "$norm" >/dev/null 2>&1; then
    echo "$(date '+%F %T') [WARN] Skip (not array after normalize): $f" | tee -a "$LOG_FILE"
    continue
  fi

  # chat_logs 객체에 병합
  jq --arg k "$key" --slurpfile v "$norm" '. + {($k): $v[0]}' "$CHAT_OBJ" > "${CHAT_OBJ}.tmp" \
    && mv "${CHAT_OBJ}.tmp" "$CHAT_OBJ"
done

# ===== critical_segments_*.json → 배열 병합 =====
CRIT_FILES=("${DAY_DIR}"/critical_segments_*.json)
if [ "${#CRIT_FILES[@]}" -gt 0 ]; then
  # 각 파일을 배열로 강제 후 합치기 (깨진 파일 방지)
  tmp_merge="${TMPDIR}/crit_merged.json"
  echo "[]" > "$tmp_merge"
  for cf in "${CRIT_FILES[@]}"; do
    if jq -e . "$cf" >/dev/null 2>&1; then
      # 배열이면 그대로, 객체면 [객체], 그 외면 스킵
      if jq -e 'type=="array"' "$cf" >/dev/null 2>&1; then
        jq -s '.[0] + .[1]' "$tmp_merge" "$cf" > "${tmp_merge}.tmp" && mv "${tmp_merge}.tmp" "$tmp_merge"
      elif jq -e 'type=="object"' "$cf" >/dev/null 2>&1; then
        jq -s '.[0] + [.[1]]' "$tmp_merge" "$cf" > "${tmp_merge}.tmp" && mv "${tmp_merge}.tmp" "$tmp_merge"
      else
        echo "$(date '+%F %T') [WARN] Skip critical file (unsupported type): $cf" | tee -a "$LOG_FILE"
      fi
    else
      echo "$(date '+%F %T') [WARN] Skip critical file (parse error): $cf" | tee -a "$LOG_FILE"
    fi
  done
  mv "$tmp_merge" "$CRIT_ARR"
else
  echo "[]" > "$CRIT_ARR"
fi

# ===== emotion_*.json 읽기 =====
EMOTION_FILES=("${DAY_DIR}"/emotion_*.json)
if [ "${#EMOTION_FILES[@]}" -gt 0 ]; then
  latest_emotion_file="$(ls -t "${EMOTION_FILES[@]}" | head -n 1)"
  if jq -e 'type == "object"' "$latest_emotion_file" >/dev/null 2>&1; then
    cp "$latest_emotion_file" "$EMOTION_FILE_JSON"
  else
    # 배열/다른 타입이면 객체로 래핑하여 최소 스키마 보장
    jq '{data: .}' "$latest_emotion_file" > "$EMOTION_FILE_JSON" 2>/dev/null || echo "{}" > "$EMOTION_FILE_JSON"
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

# ===== 전송 전 payload 내용 출력 =====
echo "$(date '+%F %T') [DEBUG] Payload to send:" | tee -a "$LOG_FILE"
jq . "$PAYLOAD" | tee -a "$LOG_FILE"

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

