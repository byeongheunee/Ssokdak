#!/usr/bin/env bash
set -euo pipefail

# ===== 대상 경로 =====
TARGET_DIR="/home/a103/Desktop/S13P11A103/Embedded/jetson/test2"
BIN_NAMES=("main" "file_sender")   # test2의 실행파일들
PY_SCRIPT="/home/a103/Desktop/S13P11A103/AI/main_gcp.py"  # 종료 대상 파이썬 스크립트

# ===== 공통 유틸 =====
collect_pids_for_exe() {
  local exe_path="$1"
  local pids=()
  for d in /proc/[0-9]*; do
    local pid="${d#/proc/}"
    [[ -e "/proc/$pid/exe" ]] || continue
    local link
    link="$(readlink -f "/proc/$pid/exe" 2>/dev/null || true)"
    [[ -n "$link" ]] || continue
    if [[ "$link" == "$exe_path" ]]; then
      pids+=("$pid")
    fi
  done
  printf "%s\n" "${pids[@]:-}"
}

collect_pids_for_python_script() {
  # script_abs_path가 cmdline에 있거나
  # CWD가 script 디렉토리이고 cmdline 토큰에 스크립트 파일명이 있는 python 프로세스
  local script_abs="$1"
  local script_dir
  script_dir="$(dirname "$script_abs")"
  local script_name
  script_name="$(basename "$script_abs")"

  local pids=()
  for d in /proc/[0-9]*; do
    local pid="${d#/proc/}"
    [[ -e "/proc/$pid/exe" ]] || continue

    local exe
    exe="$(readlink -f "/proc/$pid/exe" 2>/dev/null || true)"
    [[ -n "$exe" ]] || continue

    # python 류만 필터
    local exe_base="${exe##*/}"
    if [[ "$exe_base" != python* && "$exe_base" != pypy* ]]; then
      continue
    fi

    local cmdline
    cmdline="$(tr '\0' ' ' <"/proc/$pid/cmdline" 2>/dev/null || true)"
    [[ -n "$cmdline" ]] || continue

    if grep -Fq -- "$script_abs" <<<"$cmdline"; then
      pids+=("$pid")
      continue
    fi

    # 상대 경로 실행 대비: CWD가 스크립트 디렉토리이고, 토큰에 스크립트명 포함
    local cwd
    cwd="$(readlink -f "/proc/$pid/cwd" 2>/dev/null || true)"
    if [[ -n "$cwd" && "$cwd" == "$script_dir" ]]; then
      # 공백 경계 기준으로 스크립트명이 토큰으로 포함되었는지 체크
      if [[ " $cmdline " == *" $script_name "* ]]; then
        pids+=("$pid")
      fi
    fi
  done
  printf "%s\n" "${pids[@]:-}"
}

wait_terminate_or_kill() {
  local -a pids=("$@")
  # 최대 10초 대기
  for _ in {1..10}; do
    sleep 1
    local alive=false
    for pid in "${pids[@]}"; do
      if kill -0 "$pid" 2>/dev/null; then
        alive=true
        break
      fi
    done
    [[ $alive == false ]] && { echo "✅ 정상 종료 완료"; return 0; }
  done

  # 아직 살아있으면 KILL
  local leftovers=()
  for pid in "${pids[@]}"; do
    if kill -0 "$pid" 2>/dev/null; then
      leftovers+=("$pid")
    fi
  done
  if ((${#leftovers[@]} > 0)); then
    echo "⚠️ 강제 종료(PID: ${leftovers[*]})"
    kill -KILL "${leftovers[@]}" 2>/dev/null || true
  else
    echo "✅ 정상 종료 완료"
  fi
}

uniq_pids() {
  awk '!seen[$0]++'
}

# ===== 사전 검사 =====
if [[ ! -d "$TARGET_DIR" ]]; then
  echo "❌ 대상 디렉토리가 없습니다: $TARGET_DIR"
fi

# ===== main/send 종료 =====
declare -a ALL_PIDS=()
for bin in "${BIN_NAMES[@]}"; do
  exe="${TARGET_DIR}/${bin}"
  if [[ ! -x "$exe" ]]; then
    echo "ℹ️ 실행파일이 없거나 실행 권한이 없습니다: $exe (건너뜀)"
    continue
  fi
  mapfile -t found < <(collect_pids_for_exe "$exe" || true)
  if ((${#found[@]} == 0)); then
    echo "ℹ️ 실행 중인 ${bin} 프로세스 없음: $exe"
    continue
  fi
  echo "🛑 종료 대상(${bin}): ${found[*]}"
  for pid in "${found[@]}"; do kill -TERM "$pid" 2>/dev/null || true; done
  wait_terminate_or_kill "${found[@]}"
done

# ===== main_gcp.py 종료 =====
if [[ -f "$PY_SCRIPT" ]]; then
  mapfile -t py_pids < <(collect_pids_for_python_script "$PY_SCRIPT" | uniq_pids || true)
  if ((${#py_pids[@]} == 0)); then
    echo "ℹ️ 실행 중인 main_gcp.py 프로세스 없음: $PY_SCRIPT"
  else
    echo "🛑 종료 대상(main_gcp.py): ${py_pids[*]}"
    for pid in "${py_pids[@]}"; do kill -TERM "$pid" 2>/dev/null || true; done
    wait_terminate_or_kill "${py_pids[@]}"
  fi
else
  echo "ℹ️ 스크립트 파일이 존재하지 않습니다: $PY_SCRIPT (건너뜀)"
fi

