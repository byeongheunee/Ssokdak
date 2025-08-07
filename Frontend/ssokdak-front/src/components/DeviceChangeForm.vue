<template>
    <form class="device-change-form" @submit.prevent="handleSubmit">
        <!-- 좌우 배치 -->
        <div class="device-change-layout">
            <!-- 왼쪽 -->
            <!-- 아이 선택 -->
            <div class="left-section">
                <label class="section-label">아이 선택</label>

                <!-- 아이 리스트 -->
                <div class="child-name-list">
                    <div
                        v-for="child in children"
                        :key="child"
                        class="child-radio-option"
                        @click="deviceInfo.childName = child"
                        :class="{ selected: deviceInfo.childName === child }"
                    >
                        <span class="dot"></span>
                        {{ child }}
                    </div>
                </div>
            </div>
            <!-- 오른쪽 -->
            <div class="right-section">
                <!-- 목소리 변경 -->
                <div class="voice-section">
                    <label class="section-label">목소리 변경</label>
                    <p class="section-description">보호자님의 아이가 원하는 목소리를 선택해주세요.</p>
                    <div class="voice-options">
                        <label class="voice-option" v-for="voice in voiceOptions" :key="voice.value">
                            <input
                                type="radio"
                                v-model="deviceInfo.voice"
                                :value="voice.value"
                            />
                            <span class="voice-icon">🔊</span>
                            {{ voice.label }}
                        </label>
                    </div>
                </div>

                <!-- 감지어 수정 -->
                <div class="detect-word-section">
                    <label class="section-label">감지어 수정</label>
                    <p class="section-description">
                        감지어는 기본적으로 욕설, 폭력, 우울 등의 카테고리 내에서 '쏙닥' 연구팀이 설정한 위험 단어들이 포함되어 있습니다.
                    </p>
                    <div class="detect-word-input">
                        <input
                            v-model="newDetectWord"
                            @keyup.enter="addDetectWord"
                            placeholder="감지어를 입력하세요."
                        />
                        <button type="button" @click="addDetectWord">등록</button>
                    </div>
                    <div class="detect-word-list">
                        <span class="detect-tag" v-for="(word, idx) in deviceInfo.detectWord" :key="idx">
                            {{ word }}
                            <button type="button" @click="removeDetectWord(idx)">x</button>
                        </span>
                    </div>
                </div>
            </div>
        </div>
        
        <!-- 저장 버튼 -->
        <div class="button-section">
            <button
                type="submit"
                class="input-submit-btn"
                :disabled="!canSubmit"
            >
                저장
            </button>
        </div>
    </form>
</template>

<script>
export default {
    name: "DeviceChangeForm",
    data() {
        return {
            children: ["김싸피", "김이진", "김시연"],
            voiceOptions: [
                { label: "남자아이 목소리", value: "boy" },
                { label: "여자아이 목소리", value: "girl" },
                { label: "기본 목소리", value: "default" },
            ],
            deviceInfo: {
                voice: "",
                detectWord: [],
                childName: "",
            },
            newDetectWord: "",
        }
    },
    computed: {
        canSubmit() {
            // 모든 필드가 입력되고, 유효성 검사를 통과해야 한다.
            return this.deviceInfo.childName && this.deviceInfo.voice;
        },
    },
    methods: {
        handleSubmit() {
            if (this.canSubmit) {
                console.log("기기 정보:", this.deviceInfo)
                // 기기정보 수정 API 호출
                alert("기기정보 수정이 완료되었습니다.")
                // 설정으로 이동
            }
        },
        addDetectWord() {
            const word = this.newDetectWord.trim();
            if (word && !this.deviceInfo.detectWord.includes(word)) {
                this.deviceInfo.detectWord.push(word);
                this.newDetectWord = "";
            }
        },
        removeDetectWord(idx) {
            this.deviceInfo.detectWord.splice(idx, 1);
        }
    }
}

</script>

<style scoped>
.device-change-form {
    display: flex;
    flex-direction: column;
    gap: 1.5rem;
}

/* 좌우 레이아웃 */
.device-change-layout {
    display: flex;
    justify-content: center;
    gap: 4rem;
}

/* 왼쪽 */
.left-section {
    display: flex;
    flex-direction: column;
    align-items: center;
    text-align: center;
}

/* 오른쪽 */
.right-section {
    flex: 2;
    display: flex;
    flex-direction: column;
    gap: 2rem;
}

/* 섹션 제목 */
.section-label {
    font-size: 1.2rem;
    font-weight: bold;
    color: #333;
    margin-bottom: 0.5rem;
    text-align: left;
    width: 100%;
}

.section-description {
    font-size: 0.95rem;
    color: #666;
    line-height: 1.4;
}

/* 아이 리스트 */
.child-name-list {
    display: flex;
    flex-direction: column;
    gap: 1rem;
    margin-top: 0.5rem;
}

.child-radio-option {
    display: flex;
    align-items: center;
    gap: 0.6rem;
    font-size: 1rem;
    font-family: 'Pretendard';
    color: #bbb;
    cursor: pointer;
    transition: all 0.2s ease;
}

.child-radio-option .dot {
  width: 14px;
  height: 14px;
  background-color: #e0e0e0;
  border-radius: 50%;
  transition: background-color 0.2s ease;
}

/* 선택 시 스타일 변경 */
.child-radio-option.selected {
  color: #333;
  font-weight: 600;
}

.child-radio-option.selected .dot {
  background-color: #555;
  box-shadow: 0 2px 4px rgba(0, 0, 0, 0.2);
}

/* 목소리 변경 */
.voice-section {
    background-color: #f9f9f9;
    padding: 1rem;
    border-radius: 1rem;
    box-shadow: 0 0 4px rgba(0, 0, 0, 0.05);
}

.voice-options {
    display: flex;
    flex-direction: column;
    gap: 0.8rem;
}

.voice-option {
    display: flex;
    align-items: center;
    gap: 0.6rem;
    font-size: 1rem;
    color: #333;
}

.voice-icon {
    font-size: 1.2rem;
}

/* 감지어 입력 */
.detect-word-section {
    background-color: #f9f9f9;
    padding: 1rem;
    border-radius: 1rem;
    box-shadow: 0 0 4px rgba(0, 0, 0, 0.05);
}

.detect-word-input {
    display: flex;
    gap: 0.5rem;
    margin-top: 0.5rem;
}

.detect-word-input input {
  flex: 1;
  padding: 0.5rem 1rem;
  border-radius: 8px;
  border: 1px solid #ccc;
  font-family: 'Pretendard';
  font-size: 1rem;
}

.detect-word-input button {
  padding: 0.5rem 1.2rem;
  background-color: #07294e;
  color: white;
  border: none;
  border-radius: 8px;
  cursor: pointer;
  font-weight: 500;
  font-family: 'Pretendard';
}

/* 감지어 태그 리스트 */
.detect-word-list {
  display: flex;
  flex-wrap: wrap;
  gap: 0.5rem;
  margin-top: 0.5rem;
}

.detect-tag {
  background-color: #f5e6e6;
  color: #333;
  padding: 0.4rem 0.8rem;
  border-radius: 20px;
  font-size: 0.9rem;
  font-family: 'Pretendard';
  display: flex;
  align-items: center;
  gap: 0.4rem;
}

.detect-tag button {
  background: none;
  border: none;
  color: #a33;
  font-weight: bold;
  cursor: pointer;
  font-size: 1rem;
  line-height: 1;
}

/* Button Section */
.button-section {
  display: flex;
  justify-content: center;
  margin-top: 1.5rem;
}

.input-submit-btn {
  width: 200px;
  height: 50px;
  border: none;
  border-radius: 25px;
  background-color: #07294e;
  color: white;
  font-size: 1.1rem;
  font-weight: 600;
  font-family: 'Pretendard';
  cursor: pointer;
  transition: background-color 0.3s ease;
}
</style>