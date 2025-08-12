#!/usr/bin/env bash
set -euo pipefail

# ===== 경로 설정 =====
TEST2_DIR="/home/a103/Desktop/S13P11A103/Embedded/jetson/test2"
AI_DIR="/home/a103/Desktop/S13P11A103/AI"
MAIN_BIN="${TEST2_DIR}/main"
SEND_BIN="${TEST2_DIR}/file_sender"

PY_SCRIPT="${AI_DIR}/main_gcp.py"
VENV_DIR="${AI_DIR}/venv"
VENV_PY="${VENV_DIR}/bin/python3"   # 가상환경의 python3 (source 없이도 venv 사용 가능)

# ===== 로그/ PID 경로 =====
TEST2_LOG_DIR="${TEST2_DIR}/logs"
AI_LOG_DIR="${AI_DIR}/logs"
mkdir -p "$TEST2_LOG_DIR" "$AI_LOG_DIR"

MAIN_PID="${TEST2_DIR}/main.pid"
SEND_PID="${TEST2_DIR}/send.pid"
PY_PID="${AI_DIR}/main_gcp.pid"

ts() { date +"%Y%m%d_%H%M%S"; }

# ===== 실행 중 여부 판단 =====
is_running_exe() {
  local exe_path="$1"
  for d in /proc/[0-9]*; do
    [[ -e "$d/exe" ]] || continue
    local link
    link="$(readlink -f "$d/exe" 2>/dev/null || true)"
    [[ -n "$link" ]] || continue
    if [[ "$link" == "$exe_path" ]]; then
      echo "${d#/proc/}"
      return 0
    fi
  done
  return 1
}

is_running_py_script() {
  local script_abs="$1"
  for d in /proc/[0-9]*; do
    [[ -r "$d/cmdline" ]] || continue
    # python 류만 체크
    local exe
    exe="$(readlink -f "$d/exe" 2>/dev/null || true)"
    [[ "$exe" =~ /python[0-9.]*$ || "$exe" =~ /pypy[0-9.]*$ ]] || continue
    local cmdline
    cmdline="$(tr '\0' ' ' <"$d/cmdline" 2>/dev/null || true)"
    [[ -n "$cmdline" ]] || continue
    if grep -Fq -- "$script_abs" <<<"$cmdline"; then
      echo "${d#/proc/}"
      return 0
    fi
  done
  return 1
}

# ===== 시작 함수 =====
start_exe() {
  local exe_path="$1"
  local workdir="$2"
  local log_dir="$3"
  local pid_file="$4"
  local name="$5"

  if ! [[ -x "$exe_path" ]]; then
    echo "❌ 실행파일이 없거나 실행권한 없음: $exe_path"
    return 1
  fi

  if pid="$(is_running_exe "$exe_path")"; then
    echo "ℹ️ 이미 실행 중(${name}) PID=${pid} → 건너뜀"
    return 0
  fi

  local log="${log_dir}/${name}_$(ts).log"
  echo "▶️  시작: ${name}  (log: $log)"
  (
    cd "$workdir"
    nohup "$exe_path" >>"$log" 2>&1 &
    echo $! > "$pid_file"
  )
  sleep 0.5
  if pid="$(is_running_exe "$exe_path")"; then
    echo "✅ 실행됨(${name}) PID=${pid}"
  else
    echo "⚠️ 실행 확인 실패(${name}). 로그 확인: $log"
    return 1
  fi
}

start_py_with_venv() {
  local venv_dir="$1"
  local venv_py="$2"
  local script="$3"
  local workdir="$4"
  local log_dir="$5"
  local pid_file="$6"
  local name="$7"

  if ! [[ -d "$venv_dir" && -x "$venv_py" ]]; then
    echo "❌ 가상환경이 없거나 python 실행 불가: $venv_dir"
    return 1
  fi
  if ! [[ -f "$script" ]]; then
    echo "❌ 스크립트 없음: $script"
    return 1
  fi

  if pid="$(is_running_py_script "$script")"; then
    echo "ℹ️ 이미 실행 중(${name}) PID=${pid} → 건너뜀"
    return 0
  fi

  local log="${log_dir}/${name}_$(ts).log"
  echo "▶️  시작: ${name} (venv)  (log: $log)"

  # 방법 A: venv의 python 바이너리로 직접 실행 (권장, 비대화형 환경에 안전)
  (
    cd "$workdir"
    nohup "$venv_py" "$script" >>"$log" 2>&1 &
    echo $! > "$pid_file"
  )

  # 방법 B(주석): 'source venv/bin/activate'를 써서 실행하고 싶다면 아래 사용
  # (
  #   cd "$workdir"
  #   # shellcheck disable=SC1090
  #   source "${venv_dir}/bin/activate"
  #   nohup python3 "$script" >>"$log" 2>&1 &
  #   echo $! > "$pid_file"
  # )

  sleep 0.5
  if pid="$(is_running_py_script "$script")"; then
    echo "✅ 실행됨(${name}) PID=${pid}"
  else
    echo "⚠️ 실행 확인 실패(${name}). 로그 확인: $log"
    return 1
  fi
}

# ===== 실제 실행 =====
start_exe "$MAIN_BIN" "$TEST2_DIR" "$TEST2_LOG_DIR" "$MAIN_PID" "main"
start_exe "$SEND_BIN" "$TEST2_DIR" "$TEST2_LOG_DIR" "$SEND_PID" "send"
start_py_with_venv "$VENV_DIR" "$VENV_PY" "$PY_SCRIPT" "$AI_DIR" "$AI_LOG_DIR" "$PY_PID" "main_gcp.py"

