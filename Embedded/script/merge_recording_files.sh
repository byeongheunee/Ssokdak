#!/bin/bash

BASE_DIR="../../AI/chat_logs"
RECEIVE_DIR="../records/received"
RESPONSE_DIR="../records/response"
MERGED_DIR="../records/merged"
SILENCE_FILE="../records/silence_0.5s.wav"

echo "=== $(date '+%Y-%m-%d %H:%M:%S') ==="
mkdir -p "$MERGED_DIR"

# 무음 파일 생성 (0.5초)
if [ ! -f "$SILENCE_FILE" ]; then
    sox -n -r 16000 -c 1 -b 16 "$SILENCE_FILE" trim 0.0 0.5
fi

for dir in "$BASE_DIR"/*; do
    if [ -d "$dir" ]; then
        for file in "$dir"/critical_segments*.json; do
            if [ -f "$file" ]; then
                echo "📁 디렉토리: $dir"
                echo "📄 파일: $(basename "$file")"
                echo "🎧 감정 분석된 오디오 파일 목록:"

                declare -A date_targets  # 날짜별 타겟 시간 배열

                # 1. 날짜별 타겟 그룹화
                while read -r audio_filename; do
                    date="${audio_filename:0:8}"
                    time="${audio_filename:9:6}"
                    time=$(echo "$time" | tr -d '\r\n ')
                    date_targets["$date"]+="$time "
                done < <(jq -r '.[].file' "$file")

                # 2. 날짜별 병합 처리
                for date_part in "${!date_targets[@]}"; do
                    IFS=' ' read -r -a target_times <<< "${date_targets[$date_part]}"

                    declare -A used_pair_map
                    merged_parts=()

                    # 수신/응답 파일 목록 정렬
                    mapfile -t recv_times < <(find "$RECEIVE_DIR/$date_part" -maxdepth 1 -type f -name "*.wav" | sed -n 's/.*\/\([0-9]\{6\}\)\.wav/\1/p' | sort)
                    mapfile -t resp_times < <(find "$RESPONSE_DIR/$date_part" -maxdepth 1 -type f -name "*.wav" | sed -n 's/.*\/\([0-9]\{6\}\)\.wav/\1/p' | sort)

                    for time_part in "${target_times[@]}"; do
                        target_index=-1
                        for i in "${!recv_times[@]}"; do
                            if [ "${recv_times[$i]}" == "$time_part" ]; then
                                target_index=$i
                                break
                            fi
                        done

                        [ "$target_index" -eq -1 ] && continue

                        for offset in {-2..1}; do
                            idx=$((target_index + offset))
                            [ "$idx" -lt 0 ] || [ "$idx" -ge "${#recv_times[@]}" ] && continue

                            recv_time="${recv_times[$idx]}"
                            recv_path="$RECEIVE_DIR/$date_part/${date_part}_$recv_time.wav"
                            [ -f "$recv_path" ] || continue

                            # 가장 가까운 응답 찾기
                            min_diff=999999
                            closest_resp=""
                            for r_time in "${resp_times[@]}"; do
                                r_ts=$(date -d "${date_part:0:4}-${date_part:4:2}-${date_part:6:2} ${r_time:0:2}:${r_time:2:2}:${r_time:4:2}" +%s 2>/dev/null)
                                t_ts=$(date -d "${date_part:0:4}-${date_part:4:2}-${date_part:6:2} ${recv_time:0:2}:${recv_time:2:2}:${recv_time:4:2}" +%s 2>/dev/null)
                                [ -z "$r_ts" ] || [ -z "$t_ts" ] && continue
                                diff=$((r_ts - t_ts))
                                diff=${diff#-}
                                [ "$diff" -lt "$min_diff" ] && min_diff=$diff && closest_resp="$RESPONSE_DIR/$date_part/${date_part}_$r_time.wav"
                            done

                            pair_key="$recv_path|$closest_resp"
                            if [ -f "$closest_resp" ] && [ -z "${used_pair_map[$pair_key]}" ]; then
                                merged_parts+=("$recv_path" "$SILENCE_FILE" "$closest_resp" "$SILENCE_FILE")
                                used_pair_map["$pair_key"]=1
                            fi
                        done
                    done

                    if [ "${#merged_parts[@]}" -gt 0 ]; then
                        unset 'merged_parts[-1]'  # 마지막 무음 제거

                        first="${target_times[0]}"
                        last="${target_times[-1]}"
                        out_subdir="$MERGED_DIR/$date_part"
                        mkdir -p "$out_subdir"
						
						# 변경된 파일명 형식: YYYYMMDD_starttarget_endtarget.wav
						out_file="$out_subdir/${date_part}_${first}_${last}.wav"

                        sox "${merged_parts[@]}" "$out_file"
                        echo "✅ 병합 완료: $out_file"
                    else
                        echo "🚫 병합할 쌍 없음: $date_part"
                    fi

                    echo "----------------------------"
                done
            fi
        done
    fi
done

