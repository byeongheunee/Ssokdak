import os

# 현재 사용하는 가상환경 경로 확인 (예: merged_env)
env_name = "merged_env"
python_version = "3.10"

# 패치할 파일 경로
file_path = f"/home/j-i13a103/.conda/envs/{env_name}/lib/python{python_version}/site-packages/TTS/tts/models/xtts.py"

# 수정 전/후 라인
target_line = 'checkpoint = load_fsspec(model_path, map_location=torch.device("cpu"))["model"]'
replacement_line = 'checkpoint = load_fsspec(model_path, map_location=torch.device("cpu"), weights_only=False)["model"]'

# 파일이 실제 존재하는지 확인
if not os.path.exists(file_path):
    print(f"❌ 파일 경로가 존재하지 않음: {file_path}")
    exit(1)

# 파일 수정
with open(file_path, "r", encoding="utf-8") as f:
    lines = f.readlines()

with open(file_path, "w", encoding="utf-8") as f:
    modified = False
    for line in lines:
        if target_line in line:
            f.write(line.replace(target_line, replacement_line))
            modified = True
        else:
            f.write(line)

if modified:
    print("✅ xtts.py 파일 수정 완료!")
else:
    print("⚠️ 수정 대상 라인이 존재하지 않음. 이미 수정되었거나 다른 코드일 수 있음.")