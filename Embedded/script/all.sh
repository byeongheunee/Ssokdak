#!/usr/bin/env bash
set -euo pipefail

# === 경로 설정 ===
SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"

# 개별 스크립트들 (Embedded/script 폴더)
STOP_IOT="${SCRIPT_DIR}/stop_iot.sh"
MERGE_RECORDINGS="${SCRIPT_DIR}/merge_recording_files.sh"
SEND_RECORDS="${SCRIPT_DIR}/send_records.sh"
SEND_CONVERSATION="${SCRIPT_DIR}/send_conversation.sh"
UPDATE_INFO="${SCRIPT_DIR}/update_informations.sh"
START_IOT="${SCRIPT_DIR}/start_iot.sh"

# 가상환경과 파이썬 스크립트 (AI 폴더)
VENV_PY="/home/a103/Desktop/S13P11A103/AI/venv/bin/python3"
EMOTION_PY="/home/a103/Desktop/S13P11A103/AI/emotion_analyzer.py"

ts() { date "+%Y-%m-%d %H:%M:%S"; }

run_step() {
  echo "[$(ts)] ▶ $*"
  "$@"
  echo "[$(ts)] ✓ 완료: $*"
}

run_sh() {
  local target="$1"
  if [[ -x "$target" ]]; then
    run_step "$target"
  else
    # 실행권한이 없어도 동작하도록 bash로 실행
    run_step bash "$target"
  fi
}

# === 실행 순서 ===
echo "[$(ts)] ===== IOT 파이프라인 시작 ====="

# 1) stop_iot.sh
run_sh "$STOP_IOT"

# 2) emotion_analyzer.py (venv 파이썬으로 실행)
if [[ ! -x "$VENV_PY" ]]; then
  echo "[$(ts)] 오류: 가상환경 파이썬이 없습니다: $VENV_PY" >&2
  exit 1
fi
if [[ ! -f "$EMOTION_PY" ]]; then
  echo "[$(ts)] 오류: 스크립트를 찾을 수 없습니다: $EMOTION_PY" >&2
  exit 1
fi
run_step "$VENV_PY" "$EMOTION_PY"

# 3) merge_recording_files.sh
run_sh "$MERGE_RECORDINGS"

# 4) send_records.sh
run_sh "$SEND_RECORDS"

# 5) send_conversation.sh
run_sh "$SEND_CONVERSATION"

# 6) update_informations.sh
run_sh "$UPDATE_INFO"

# 7) start_iot.sh
run_sh "$START_IOT"

echo "[$(ts)] ===== IOT 파이프라인 완료 ====="

