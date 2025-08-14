#!/bin/bash
set -euo pipefail

# ===== 설정 =====
BASE_DIR="../../AI/chat_logs"
RECEIVE_DIR="../records/received"
RESPONSE_DIR="../records/response"
MERGED_DIR="../records/merged"
SILENCE_FILE="../records/silence_0.5s.wav"

# ===== 헬퍼 =====
log()  { echo "$@"; }
dbg()  { [ "${DEBUG:-0}" = "1" ] && echo "[DBG] $*" || true; }
warn() { echo "[WARN] $*" >&2; }
err()  { echo "[ERR]  $*" >&2; }

# ===== 시작 =====
log "=== $(date '+%Y-%m-%d %H:%M:%S') ==="
mkdir -p "$MERGED_DIR"

# ===== 필수 도구 확인 =====
command -v jq  >/dev/null 2>&1 || { err "jq 가 필요합니다. 설치 후 다시 실행하세요."; exit 1; }
command -v sox >/dev/null 2>&1 || { err "sox 가 필요합니다. 설치 후 다시 실행하세요."; exit 1; }

# ===== 무음 파일 생성 (0.5초, 16kHz/mono/16bit) =====
if [ ! -f "$SILENCE_FILE" ]; then
  log "[INFO] 무음 생성: $SILENCE_FILE"
  sox -n -r 16000 -c 1 -b 16 "$SILENCE_FILE" trim 0.0 0.5
fi

# ===== WAV 정규화 함수 (16kHz/mono/16bit) =====
normalize_wav() {
  local in="$1" out="$2"
  sox -q "$in" -r 16000 -c 1 -b 16 "$out"
}

# ===== 메인 루프 =====
for dir in "$BASE_DIR"/*; do
  [ -d "$dir" ] || continue

  for file in "$dir"/critical_segments*.json; do
    [ -f "$file" ] || continue

    log "📁 디렉토리: $dir"
    log "📄 파일: $(basename "$file")"
    log "🎧 감정 분석된 오디오 파일 목록:"

    # --- 타깃 시간 수집 ---
    declare -A date_targets
    declare -A date_targets_count

    while read -r audio_filename; do
      fname="$(basename "$audio_filename")"
      if [[ "$fname" =~ ^([0-9]{8})_([0-9]{6})\.wav$ ]]; then
        date_part="${BASH_REMATCH[1]}"
        time_part="${BASH_REMATCH[2]}"
        date_targets["$date_part"]+="${time_part} "
        date_targets_count["$date_part"]=$(( ${date_targets_count["$date_part"]:-0} + 1 ))
        dbg "TARGET OK: date=$date_part time=$time_part"
      else
        warn "TARGET SKIP: 패턴 불일치 '$fname'"
      fi
    done < <(jq -r '.[].file' "$file")

    # --- 날짜별 처리 ---
    for date_part in "${!date_targets[@]}"; do
      IFS=' ' read -r -a target_times <<< "${date_targets[$date_part]}"
      log "[INFO] 타겟 요약: date=$date_part count=${date_targets_count[$date_part]:-0}"

      recv_dir="$RECEIVE_DIR/$date_part"
      resp_dir="$RESPONSE_DIR/$date_part"

      if [ ! -d "$recv_dir" ]; then warn "수신 디렉토리 없음: $recv_dir"; fi
      if [ ! -d "$resp_dir" ]; then warn "응답 디렉토리 없음: $resp_dir"; fi

      # HHMMSS 목록
      mapfile -t recv_times < <(
        [ -d "$recv_dir" ] && find "$recv_dir" -maxdepth 1 -type f -name "*.wav" -printf "%f\n" \
          | sed -n 's/^[0-9]\{8\}_\([0-9]\{6\}\)\.wav$/\1/p' | sort || true
      )
      mapfile -t resp_times < <(
        [ -d "$resp_dir" ] && find "$resp_dir" -maxdepth 1 -type f -name "*.wav" -printf "%f\n" \
          | sed -n 's/^[0-9]\{8\}_\([0-9]\{6\}\)\.wav$/\1/p' | sort || true
      )

      echo "detected recv_files : ${recv_times[@]}"
      echo "detected resp_files : ${resp_times[@]}"

      # === 핵심: receive 기준 단일 맵으로 4쌍(-2,-1,0,+1) 수집 후 중복/겹침 제거 ===
      # selected_recv_map[HHMMSS] = "recv_path|resp_path|diffsec"
      declare -A selected_recv_map

      # recv 인덱스 조회를 빠르게 하기 위한 맵
      declare -A recv_index_map
      for i in "${!recv_times[@]}"; do recv_index_map["${recv_times[$i]}"]="$i"; done

      base_date="${date_part:0:4}-${date_part:4:2}-${date_part:6:2}"

      for tgt in "${target_times[@]}"; do
        [ -n "$tgt" ] || continue
        idx="${recv_index_map[$tgt]:--1}"
        if [ "$idx" -lt 0 ]; then
          warn "RECV MISS: 타겟($tgt) 시간의 수신 파일 없음"
          continue
        fi

        # offsets: -2, -1, 0(타깃), +1
        for offset in -2 -1 0 1; do
          ridx=$((idx + offset))
          [ "$ridx" -ge 0 ] && [ "$ridx" -lt "${#recv_times[@]}" ] || continue

          rtime="${recv_times[$ridx]}"
          recv_path="$RECEIVE_DIR/$date_part/${date_part}_$rtime.wav"
          [ -f "$recv_path" ] || { warn "RECV FILE MISSING: $recv_path"; continue; }

          # 가장 가까운 response 매칭
          recv_ts=$(date -d "$base_date ${rtime:0:2}:${rtime:2:2}:${rtime:4:2}" +%s 2>/dev/null || echo "")
          [ -n "$recv_ts" ] || { warn "TS PARSE FAIL(recv): $rtime"; continue; }

          min_diff=999999
          best_resp_path=""
          for rt in "${resp_times[@]}"; do
            rts=$(date -d "$base_date ${rt:0:2}:${rt:2:2}:${rt:4:2}" +%s 2>/dev/null || echo "")
            [ -n "$rts" ] || continue
            d=$(( rts - recv_ts )); [ "$d" -lt 0 ] && d=$(( -d ))
            if [ "$d" -lt "$min_diff" ]; then
              min_diff="$d"
              best_resp_path="$RESPONSE_DIR/$date_part/${date_part}_$rt.wav"
            fi
          done

          if [ -z "$best_resp_path" ] || [ ! -f "$best_resp_path" ]; then
            warn "RESP MISS: $rtime 에 대한 응답 없음"
            continue
          fi

          # 이미 선택된 receive면 diff 작은 쪽 유지
          if [ -n "${selected_recv_map[$rtime]:-}" ]; then
            old="${selected_recv_map[$rtime]}"
            old_diff="${old##*|}"             # 마지막 필드
            old_diff="${old_diff:-999999}"
            if [ "$min_diff" -lt "$old_diff" ]; then
              selected_recv_map["$rtime"]="$recv_path|$best_resp_path|$min_diff"
              dbg "UPDATE BEST: $rtime (Δ${min_diff}s)"
            else
              dbg "KEEP BEST: $rtime (Δ${old_diff}s)"
            fi
          else
            selected_recv_map["$rtime"]="$recv_path|$best_resp_path|$min_diff"
            dbg "SELECT: $rtime -> $best_resp_path (Δ${min_diff}s)"
          fi
        done
      done

      # 선택된 receive가 없으면 패스
      if [ "${#selected_recv_map[@]}" -eq 0 ]; then
        log "🚫 병합할 쌍 없음: $date_part"
        log "----------------------------"
        continue
      fi

      # 시간 순 정렬
      mapfile -t chosen_times < <(printf "%s\n" "${!selected_recv_map[@]}" | sort)

      # 병합 파트 구성 (recv, silence, resp, silence …)
      merged_seq=()
      for tt in "${chosen_times[@]}"; do
        IFS='|' read -r rpath apath diff <<< "${selected_recv_map[$tt]}"
        merged_seq+=("$rpath" "$SILENCE_FILE" "$apath" "$SILENCE_FILE")
        log "[PAIR] $tt -> $(basename "$apath") (Δ${diff}s)"
      done
      # 마지막 무음 제거
      unset 'merged_seq[-1]'

      # 출력 파일명: 선택된 receive의 첫/마지막 기준
      first="${chosen_times[0]}"
      last="${chosen_times[-1]}"
      out_subdir="$MERGED_DIR/$date_part"
      mkdir -p "$out_subdir"
      out_file="$out_subdir/${date_part}_${first}_${last}.wav"

      # 정규화 후 병합
      tmpdir="$(mktemp -d)"
      dbg "normalize tmpdir=$tmpdir"

      norm_parts=()
      idxn=0
      for ip in "${merged_seq[@]}"; do
        if [ "$ip" = "$SILENCE_FILE" ]; then
          norm_parts+=("$ip")
          continue
        fi
        [ -f "$ip" ] || { warn "SKIP(not found): $ip"; continue; }
        on="$tmpdir/$(printf "%04d" "$idxn").wav"
        if normalize_wav "$ip" "$on"; then
          norm_parts+=("$on")
          dbg "normalized: $ip -> $on"
        else
          warn "NORMALIZE FAIL: $ip (skip)"
        fi
        idxn=$((idxn+1))
      done

      if [ "${#norm_parts[@]}" -le 1 ]; then
        warn "정규화된 입력이 부족하여 병합 생략"
        rm -rf "$tmpdir"
        log "----------------------------"
        continue
      fi

      log "[INFO] sox 병합 시작 -> $out_file"
      dbg "[DBG] sox args (${#norm_parts[@]}): ${norm_parts[*]}"
      sox "${norm_parts[@]}" "$out_file"
      log "✅ 병합 완료: $out_file"
      rm -rf "$tmpdir"
      log "----------------------------"
    done
  done
done

