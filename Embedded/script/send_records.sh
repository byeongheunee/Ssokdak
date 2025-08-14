#!/usr/bin/env bash
# ===== 강력 디버그/에러 추적 =====
set -euo pipefail
export PS4='+ ${BASH_SOURCE}:${LINENO}: '
trap 'echo "[ERR] at ${BASH_SOURCE}:${LINENO} (exit=$?)" >&2' ERR
[ "${DEBUG:-0}" = "1" ] && set -x

# ===== 설정 =====
BASE_DIR="/home/a103/Desktop/S13P11A103/Embedded/records/merged"
DATE="${1:-$(date +%Y%m%d)}"
DAY_DIR="${BASE_DIR}/${DATE}"

DEVICE_SERIAL_NUMBER="${DEVICE_SERIAL_NUMBER:-leehong123}"
API_BASE_URL="${API_BASE_URL:-http://127.0.0.1:3000}"
IOT_API_KEY="${IOT_API_KEY:-dev-key-change-me}"
CURL_TIMEOUT="${CURL_TIMEOUT:-30}"

# 스킴 보정
if ! [[ "$API_BASE_URL" =~ ^https?:// ]]; then
  API_BASE_URL="http://${API_BASE_URL}"
fi

# ===== 로그/락 =====
LOG_DIR="/home/a103/Desktop/log"
LOG_FILE="${LOG_DIR}/iot_records_sender.log"
LOCK_FILE="${LOG_DIR}/send_records.lock"
mkdir -p "$LOG_DIR"

log() { echo "$(date '+%F %T') $*" | tee -a "$LOG_FILE"; }

# ===== 선행 체크 =====
if [ ! -d "$DAY_DIR" ]; then
  log "[INFO] No directory for ${DATE}: ${DAY_DIR}"
  exit 0
fi

# 중복 실행 방지
exec 9>"$LOCK_FILE"
if ! flock -n 9; then
  log "[INFO] Another instance is running. Exit."
  exit 0
fi

log "[INFO] Using API_BASE_URL=${API_BASE_URL}"
log "[INFO] Sending .wav files from ${DAY_DIR} for serial=${DEVICE_SERIAL_NUMBER}"

# ===== 업로드 루프 =====
shopt -s nullglob
count_total=0
count_sent=0

wav_list=("${DAY_DIR}"/*.wav)
if [ "${#wav_list[@]}" -eq 0 ]; then
  log "[INFO] No .wav files in ${DAY_DIR}"
fi

for f in "${wav_list[@]}"; do
  [ -e "$f" ] || break
  ((++count_total))

  SENT_MARK="${f}.sent"
  if [ -f "$SENT_MARK" ]; then
    log "[INFO] Skip already sent: $(basename "$f")"
    continue
  fi

  # --- 디버그 포인트 1: 파일 픽업
  log "[DEBUG] picked file: $f"

  # 파일명/URL/사이즈
  filename="$(basename "$f")" || { log "[ERR] basename failed for $f"; continue; }
  url="${API_BASE_URL}/api/device/records?serial=${DEVICE_SERIAL_NUMBER}"
  if fsize=$(stat -c%s "$f" 2>/dev/null); then :; else fsize=$(wc -c <"$f" | tr -d ' '); fi

  # --- 디버그 포인트 2: 전송 직전
  log "[INFO] POST -> ${url} (file=${filename}, size=${fsize} bytes, record_date=${DATE})"

  TMPDIR="$(mktemp -d)"
  RESP="${TMPDIR}/resp.json"

  # ===== 견고한 업로드: 연결 닫기/Expect 비활성/HTTP1.1 + (52/000) 재시도 =====
  max_retry=3
  attempt=1
  code=""
  curl_exit=0

  while :; do
    set +e
    CURL_RESULT="$(
      curl -v -sS --http1.1 -m "${CURL_TIMEOUT}" \
        --retry 0 \
        -w 'code=%{http_code} time_total=%{time_total} size_upload=%{size_upload}\n' \
        -o "$RESP" \
        -H "x-api-key: ${IOT_API_KEY}" \
        -H "Connection: close" \
        -H "Expect:" \
        -F "audio=@${f};type=audio/wav" \
        -F "filename=${filename}" \
        -F "record_date=${DATE}" \
        -X POST "$url"
    )"
    curl_exit=$?
    set -e

    code=$(echo "$CURL_RESULT" | sed -n 's/.*code=\([0-9][0-9][0-9]\).*/\1/p')
    log "[DEBUG] attempt=${attempt} curl_exit=${curl_exit} result: ${CURL_RESULT}"

    # 성공
    if [ "$curl_exit" -eq 0 ] && [[ "$code" =~ ^2 ]]; then
      break
    fi

    # 재시도 조건: Empty reply(52) 또는 헤더 미수신(code=000)
    if { [ "$curl_exit" -eq 52 ] || [ "$code" = "000" ]; } && [ "$attempt" -lt "$max_retry" ]; then
      sleep_secs=$((attempt * 2))   # 2s, 4s, ...
      log "[WARN] Empty reply (curl_exit=$curl_exit code=$code). retry in ${sleep_secs}s..."
      sleep "$sleep_secs"
      attempt=$((attempt + 1))
      continue
    fi

    # 그 외엔 중단
    break
  done

  if [ "$curl_exit" -eq 0 ] && [[ "$code" =~ ^2 ]]; then
    touch "$SENT_MARK"
    ((++count_sent))
    log "[OK] Sent: ${filename} (HTTP ${code})"
    [ -s "$RESP" ] && log "[OK] Response: $(cat "$RESP")"
  else
    log "[ERROR] curl_exit=${curl_exit} HTTP ${code:-NA} for ${filename} -> ${url}"
    [ -s "$RESP" ] && log "[ERROR] Response: $(cat "$RESP")"
  fi

  rm -rf "$TMPDIR"
done

log "[INFO] Summary ${DATE}: total=${count_total}, sent=${count_sent}"

