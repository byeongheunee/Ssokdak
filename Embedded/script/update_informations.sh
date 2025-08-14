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
GCP_TTS_FILE="/home/a103/Desktop/S13P11A103/AI/gcp_tts.py"

# ===== 요청 URL =====
url="${API_BASE_URL}/api/device/descriptions?serial=${DEVICE_SERIAL_NUMBER}"
echo "[INFO] GET -> ${url}"

# ===== GET 요청 =====
TMP_JSON="$(mktemp)"
curl -sS --http1.1 -m "${CURL_TIMEOUT}" \
  -H "Connection: close" \
  -H "accept: application/json" \
  -X GET "$url" -o "$TMP_JSON"

echo "----------------------------------------"
echo "[DEBUG] 서버 응답 전체(JSON):"
cat "$TMP_JSON" | jq .
echo "----------------------------------------"

# ===== 파싱 및 저장 =====
info_val=$(jq -r '.informations // ""' "$TMP_JSON")
#wake_val=$(jq -r '.wakewords // ""' "$TMP_JSON")
wake_val=$(jq -r '.wakewords[0] // ""' "$TMP_JSON")   # 첫 번째 요소만
target_val=$(jq -r '.targetWords // ""' "$TMP_JSON")
voice_type_val=$(jq -r '.voice_type // ""' "$TMP_JSON")

# 파싱 결과 확인
echo "[DEBUG] 추출된 값:"
echo "information => $info_val"
echo "wakeword    => $wake_val"
echo "targetword  => $target_val"
echo "voice_type  => $voice_type_val"
echo "----------------------------------------"

# 파일 저장
echo "$info_val" > "$INFO_FILE"
echo "$wake_val" > "$WAKEWORD_FILE"
echo "$target_val" > "$TARGETWORD_FILE"

# ===== gcp_tts.py voice_type 반영 =====
GCP_TTS_FILE="/home/a103/Desktop/S13P11A103/AI/gcp_tts.py"
if [ -n "$voice_type_val" ]; then
  # name="ko-KR-Wavenet-X" 형태의 X 한 글자만 안전하게 교체
  if grep -qE 'name\s*=\s*"ko-KR-Wavenet-[A-Z]"' "$GCP_TTS_FILE"; then
    sed -i -E "s/(name\s*=\s*\"ko-KR-Wavenet-)[A-Z](\")/\1${voice_type_val}\2/" "$GCP_TTS_FILE"
    echo "[OK] gcp_tts.py voice_type 변경 완료 → ${voice_type_val}"
  else
    echo "[WARN] gcp_tts.py에서 'name=\"ko-KR-Wavenet-X\"' 패턴을 찾지 못했습니다. 파일 내용을 확인하세요."
  fi
else
  echo "[WARN] voiceType 값이 비어 있습니다. gcp_tts.py는 변경하지 않았습니다."
fi

echo "[OK] Updated:"
echo " - $INFO_FILE"
echo " - $WAKEWORD_FILE"
echo " - $TARGETWORD_FILE"
echo " - $GCP_TTS_FILE"

rm -f "$TMP_JSON"

