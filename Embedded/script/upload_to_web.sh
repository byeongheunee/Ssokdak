#!/bin/bash

export GOOGLE_APPLICATION_CREDENTIALS=/home/a103/firebase/webc-7a595-firebase-adminsdk-fbsvc-08b6b286c4.json


BUCKET_NAME="webc-7a595.firebasestorage.app"  # Firebase Storage 버킷명
BASE_FOLDER="/home/a103/Desktop/S13P11A103/AI/chat_logs"

# 기본 폴더 존재 여부 확인
if [ ! -d "$BASE_FOLDER" ]; then
  echo "기본 폴더가 존재하지 않습니다: $BASE_FOLDER"
  exit 1
fi

# 날짜 형식(8자리 숫자) 폴더 목록을 배열에 저장 (BASE_FOLDER 바로 아래, 깊이 1)
date_folders=()
while IFS= read -r -d '' dir; do
  folder_name=$(basename "$dir")
  if [[ $folder_name =~ ^[0-9]{8}$ ]]; then
    date_folders+=("$dir")
  fi
done < <(find "$BASE_FOLDER" -maxdepth 1 -mindepth 1 -type d -print0)

# 배열 정렬 (오래된 날짜 순으로)
IFS=$'\n' sorted_folders=($(sort <<<"${date_folders[*]}"))
unset IFS

# 정렬된 날짜 폴더 순서대로 파일 업로드 수행
for date_folder in "${sorted_folders[@]}"; do
  folder_name=$(basename "$date_folder")
  echo "폴더 처리 중 (오래된 순): $folder_name"

  # chat_폴더명*.json 파일만 처리
  for file in "$date_folder"/chat_"$folder_name"*.json; do
    echo "처리 시도: $file"  # 디버그용 출력
    if [ -f "$file" ]; then
      filename=$(basename "$file")
      echo "업로드 중: $filename"

      /home/a103/google-cloud-sdk/bin/gsutil cp "$file" "gs://$BUCKET_NAME/chat_logs/$folder_name/$filename"

      if [ $? -eq 0 ]; then
        echo "$filename 업로드 완료!"
      else
        echo "$filename 업로드 실패!"
      fi
    fi
  done
done

