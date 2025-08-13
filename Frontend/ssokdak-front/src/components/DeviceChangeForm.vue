<template>
    <form class="device-change-form" @submit.prevent="handleSubmit">
        <!-- 좌우 배치 -->
        <div class="device-change-layout">
            <!-- 왼쪽 -->
            <!-- 아이 선택 -->
            <div class="left-section">
                <label class="section-label">아이 선택</label>
                <p class="section-description">아이를 선택해주세요</p>
                <!-- 아이 리스트 -->
                <div class="child-name-list">
                    <div
                        v-for="child in children"
                        :key="child"
                        class="child-radio-option"
                        @click="selectChild(child)"
                        :class="{ selected: deviceInfo.childId === child.childId }"
                    >
                        <span class="dot"></span>
                        {{ child.childName }}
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
                        <div class="voice-option" v-for="voice in voiceOptions" :key="voice.value">
                            <span
                                class="voice-icon"
                                title="클릭하면 목소리를 미리 들어볼 수 있습니다."
                                @click="playVoice(voice.value)"
                            >
                                🔊
                            </span>
                            <label class="voice-radio-label">
                                <input
                                    type="radio"
                                    v-model="deviceInfo.voice"
                                    :value="voice.value"
                                    @change="onVoiceChange(voice)"
                                    :disabled="savingVoice"
                                />
                                {{ voice.label }}
                            </label>
                        </div>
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
                            :placeholder="deviceInfo.childId ? '감지어를 입력하세요.' : ''"
                            :disabled="!deviceInfo.childId || addingWord"
                        />
                        <button type="button" @click="addDetectWord" :disabled="!deviceInfo.childId || addingWord">
                            {{ addingWord ? '등록 중...' : '등록' }}
                        </button>
                    </div>
                    <div class="detect-word-list">
                        <!-- 디버깅용 -->
                        <div v-if="deviceInfo.detectWord.length === 0" style="color: #666; font-style: italic; margin: 0.5rem 0;">
                            등록된 감지어가 없습니다. (총 {{ deviceInfo.detectWord.length }}개)
                        </div>
                        <span 
                            class="detect-tag"
                            v-for="(item, idx) in deviceInfo.detectWord"
                            :key="item.detectWordId ?? item.word + idx"
                        >
                            {{ item.word }}
                            <button type="button" @click="removeDetectWord(item.detectWordId, idx)">
                                <img src="https://img.icons8.com/?size=10&id=95867&format=png&color=FF0000" alt="cancel">
                            </button>
                        </span>
                    </div>
                </div>
            </div>
        </div>
        
        <!-- 토스트 메시지 -->
        <Toast 
            v-if="toast.show"
            :message="toast.message"
            :type="toast.type"
            :duration="toast.duration"
        />
    </form>
</template>

<script>
import Toast from './Toast.vue';
import { getChildren, getChildDetail, addDetectWord, getDetectWords, deleteDetectWord, getDeviceInfo, changeDeviceVoice } from '../api/user'


export default {
    name: "DeviceChangeForm",
    components: {
        Toast
    },
    data() {
        return {
            // 테스트(false) / 실서비스(true) 전환
            apiEnabled: true,

            children: [],    // { childId, childName }
            voiceOptions: [
                { label: "남자 목소리", value: "A" },
                { label: "여자 목소리", value: "D" },
            ],
            // 샘플 미리듣기(테스트 모드 : /public/audio 경로 권장)
            voiceSamples: {
                // A: import.meta.env.VITE_API_BASE_URL + "/audio/A.wav",
                // D: import.meta.env.VITE_API_BASE_URL + "/audio/D.wav",
                A: "http://i13a103.p.ssafy.io:8080/audio/A.wav",
                D: "http://i13a103.p.ssafy.io:8080/audio/D.wav",
            },
            deviceInfo: {
                serialNumber: "",
                voice: "",    
                detectWord: [],    // {detectWordId, word}
                childName: "",
                childId: null,
            },
            newDetectWord: "",
            savingVoice: false,
            addingWord: false,
            // 토스트 상태
            toast: {
                show: false,
                message: '',
                type: 'success',
                duration: 2000
            }
        }
    },
    async created() {
        if (this.apiEnabled) {
            try {
                const res = await getChildren();
                console.log("자녀 목록 로드 성공:", res.data)
                this.children = res.data.map((item) => ({
                    childId: item.childId,
                    childName: item.childName
                }));
                console.log("자녀 목록:", this.children);
            } catch (err) {
            console.error("아이 목록 불러오기 실패:", err);
            }
        } else {
            // ✅ 테스트 모드 더미 데이터
            this.children = [
                { childId: 1, childName: "김싸피" },
                { childId: 2, childName: "김이진" },
                { childId: 3, childName: "김시연" },
            ]
        }
    },
    methods: {
        // 아이 선택하면
        async selectChild(child) {
            console.log(`[CHILD SELECT] 시작: ${child.childName} (${child.childId})`); // 디버깅용 로그
            
            this.deviceInfo.childName = child.childName
            this.deviceInfo.childId = child.childId

            if (this.apiEnabled) {
                // 감지어 로드 (독립적으로 처리)
                try {
                    const res = await getDetectWords(child.childId);
                    this.deviceInfo.detectWord = res.data || [];
                    console.log("감지어 로드 성공:", this.deviceInfo.detectWord);
                    console.log("감지어 개수:", this.deviceInfo.detectWord.length);
                } catch (err) {
                    console.error("감지어 로드 실패:", err);
                    this.deviceInfo.detectWord = [];
                }

                // 아이 상세 정보 및 기기 정보 로드 (별도 처리)
                try {
                    const childInfo = await getChildDetail(this.deviceInfo.childId);
                    console.log("아이 상세 정보 로드 성공:", childInfo.data);

                    // 기기 시리얼넘버 가져오기
                    const deviceSerialNumber = childInfo.data.deviceSerialNumber;
                    this.deviceInfo.serialNumber = deviceSerialNumber;
                    console.log("기기 시리얼넘버:", deviceSerialNumber);

                    // 기기 정보 로드 (시리얼넘버 유효성 확인)
                    if (deviceSerialNumber && deviceSerialNumber !== 'ABC123') {
                        const deviceInfo = await getDeviceInfo(this.deviceInfo.serialNumber);
                        console.log("기기 정보 로드 성공:", deviceInfo.data);
                        this.deviceInfo.voice = deviceInfo.data.voice_type;
                        console.log("기기 목소리 타입:", this.deviceInfo.voice);
                    } else {
                        console.log("유효하지 않은 시리얼넘버, 기기 정보 로드 생략");
                        this.deviceInfo.voice = "";
                    }

                } catch (err) {
                    console.error("아이/기기 정보 로드 실패:", err);
                    this.deviceInfo.voice = "";
                }
            } else {
                // 테스트 모드
                if (child.childId === 1) {
                    this.deviceInfo.detectWord = [
                        { detectWordId: 11, word: "위험" },
                        { detectWordId: 12, word: "아파" },
                    ];
                    this.deviceInfo.voice = "A";
                } else if (child.childId === 2) {
                    this.deviceInfo.detectWord = [{ detectWordId: 21, word: "그만" }];
                    this.deviceInfo.voice = "D";
                } else {
                    this.deviceInfo.detectWord = [];
                    this.deviceInfo.voice = "";
                }
            }
            
            console.log(`[CHILD SELECT] 완료: ${child.childName}, voice: ${this.deviceInfo.voice}, detectWords: ${this.deviceInfo.detectWord.length}개`);
            
            // 아이 선택 완료 토스트
            console.log(`[CHILD SELECT] 토스트 표시 시도: "${child.childName}" 아이가 선택되었습니다.`);
            this.showToast(`"${child.childName}" 아이가 선택되었습니다.`, "success");
        },
        // 토스트 메시지 표시
        showToast(message, type = 'success', duration = 3000) {
            console.log(`[TOAST] ${type}: ${message}`); // 디버깅용 로그
            this.toast = {
                show: false, // 먼저 false로 설정
                message: '',
                type: 'success',
                duration: 3000
            };
            
            // 다음 tick에서 토스트 표시 (Vue 반응성 보장)
            this.$nextTick(() => {
                this.toast = {
                    show: true,
                    message,
                    type,
                    duration
                };
            });
        },
        
        // 목소리 변경
        async onVoiceChange(voice) {
            console.log(`[VOICE CHANGE] 시작: ${voice.label} (${voice.value})`); // 디버깅용 로그
            
            // 아이를 선택하지 않고 목소리를 선택했다면
            if (!this.deviceInfo.childId) {
                console.log("[VOICE CHANGE] 아이가 선택되지 않음");
                this.showToast("먼저 아이를 선택해주세요.", "error");
                this.deviceInfo.voice = "";
                return;
            }

            // 이전 값 저장
            const preVoice = this.deviceInfo.voice;
            console.log(`[VOICE CHANGE] 이전 값: ${preVoice}, 새 값: ${voice.value}`);

            // 라디오 버튼 선택 시 바로 토스트로 변경 알림
            console.log(`[VOICE CHANGE] 토스트 표시 시도: 목소리가 "${voice.label}"로 변경되었습니다!`);
            this.showToast(`"${voice.label}"로 변경되었습니다!`, "success");

            if (this.apiEnabled) {
                try {
                    this.savingVoice = true;
                    // API 호출
                    await changeDeviceVoice(this.deviceInfo.serialNumber, voice.value);
                    console.log(`[VOICE CHANGE] API 성공: ${voice.value}`);
                    // API 성공 시 추가 토스트 (선택사항)
                    this.showToast(`"${voice.label}"로 성공적으로 변경되었습니다!`, "success");
                } catch (err) {
                    console.error("목소리 변경 실패:", err);
                    this.showToast("목소리 변경에 실패했습니다. 잠시 후 다시 시도해주세요.", "error");
                    // 실패 시 이전 값으로 복원
                    this.deviceInfo.voice = preVoice;
                } finally {
                    this.savingVoice = false;
                }
            } else {
                // 테스트 모드
                console.log(`[TEST] voice -> ${voice.value}`);
                // 테스트 모드에서도 실제로 voice 값 업데이트
                this.deviceInfo.voice = voice.value;
                console.log(`[VOICE CHANGE] 테스트 모드 완료: ${this.deviceInfo.voice}`);
            }
        },
        // 감지어 추가
        async addDetectWord() {
            const word = this.newDetectWord.trim();
            console.log(`[DETECT WORD] 추가 시도: "${word}"`); // 디버깅용 로그

            if (!word) {
                console.log("[DETECT WORD] 빈 단어");
                return;
            }

            if (!this.deviceInfo.childId) {
                console.log("[DETECT WORD] 아이가 선택되지 않음");
                this.showToast("아이를 먼저 선택해주세요.", "error");
                return;
            }

            if (this.apiEnabled) {
                try {
                    this.addingWord = true;
                    const { data } = await addDetectWord(this.deviceInfo.childId, word);
                    // 응답 예: {detectWordId: 123, message: "감지어가 등록되었습니다."}
                    this.deviceInfo.detectWord.push({ detectWordId: data.detectWordId, word });
                    this.newDetectWord = "";
                    console.log(`[DETECT WORD] API 성공: "${word}" 추가됨`);
                    this.showToast(`"${word}" 감지어가 추가되었습니다.`, "success");
                    console.log("감지어 추가 후 상태:", this.deviceInfo.detectWord);
                } catch (err) {
                    console.error("감지어 등록 실패:", err);
                    this.showToast("감지어 등록에 실패했습니다.", "error");
                } finally {
                    this.addingWord = false;
                }
            } else {
                // 테스트 모드
                const fakeId = Date.now();
                this.deviceInfo.detectWord.push({ detectWordId: fakeId, word });
                this.newDetectWord = "";
                console.log(`[TEST] add detect word: ${word} (id=${fakeId})`);
                console.log(`[DETECT WORD] 테스트 모드 성공: "${word}" 추가됨`);
                this.showToast(`"${word}" 감지어가 추가되었습니다.`, "success");
            }
        },
        // 감지어 삭제
        async removeDetectWord(detectWordId, idx) {
            if (detectWordId == null) return;

            const word = this.deviceInfo.detectWord[idx].word;

            if (this.apiEnabled) {
                try {
                    await deleteDetectWord(detectWordId);
                    this.deviceInfo.detectWord.splice(idx, 1);
                    this.showToast(`"${word}" 감지어가 삭제되었습니다.`, "success");
                } catch (err) {
                    console.error("감지어 삭제 실패:", err);
                    this.showToast("감지어 삭제에 실패했습니다.", "error");
                }
            } else {
                // 테스트 모드
                console.log(`[TEST] remove detect word id=${detectWordId}`);
                this.deviceInfo.detectWord.splice(idx, 1);
                this.showToast(`"${word}" 감지어가 삭제되었습니다.`, "success");
            }
        },
        // 예시 음성 출력
        async playVoice(voiceType) {
            try {
                // 아이를 선택하지 않았다면 안내 메시지
                if (!this.deviceInfo.childId) {
                    this.showToast("먼저 아이를 선택해주세요.", "error");
                    return;
                }

                const url = this.voiceSamples[voiceType];
                const audio = new Audio(url);
                
                // 로딩 상태 표시 (선택사항)
                console.log(`${voiceType} 목소리 재생 중...`);
                
                await audio.play();
                this.showToast(`${voiceType === 'A' ? '남자' : '여자'} 목소리를 재생합니다.`, "info");
            } catch (err) {
                console.error("음성 재생 실패:", err);
                this.showToast("음성 재생에 실패했습니다. 잠시 후 다시 시도해주세요.", "error");
            }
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
    align-items: stretch;
    gap: 2rem;
}

/* 왼쪽 */
.left-section {
    flex: 1;
    display: flex;
    flex-direction: column;
    background-color: #f9f9f9;
    padding: 1rem;
    border-radius: 1rem;
    box-shadow: 0 0 0.25rem rgba(0, 0, 0, 0.05); /* 4px */
    justify-content: flex-start;
}

.left-section .section-description {
    margin-top: 0;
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
    text-align: left;
    width: 100%;
}

.section-description {
    font-size: 0.95rem;
    color: #666;
    line-height: 1.4;
    margin-bottom: 0.5rem;
}

/* 아이 리스트 */
.child-name-list {
    display: flex;
    flex-direction: column;
    gap: 0.8rem;
    margin-top: 1rem;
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
  width: 0.875rem; /* 14px */
  height: 0.875rem; /* 14px */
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
  box-shadow: 0 0.125rem 0.25rem rgba(0, 0, 0, 0.2); /* 2px 4px */
}

/* 목소리 변경 */
.voice-section {
    background-color: #f9f9f9;
    padding: 1rem;
    border-radius: 1rem;
    box-shadow: 0 0 0.25rem rgba(0, 0, 0, 0.05); /* 4px */
}

.voice-options {
    display: flex;
    flex-direction: column;
    gap: 0.8rem;
}

.voice-option {
    display: flex;
    align-items: center;
    gap: 0.3rem;
    font-size: 1rem;
    color: #333;
}

.voice-radio-label {
    display: flex;
    align-items: center;
    gap: 0.5rem;
    cursor: pointer;
    flex: 1;
}

.voice-icon {
    font-size: 1.2rem;
    cursor: pointer;
    border-radius: 0.25rem;
}

/* 감지어 입력 */
.detect-word-section {
    background-color: #f9f9f9;
    padding: 1rem;
    border-radius: 1rem;
    box-shadow: 0 0 0.25rem rgba(0, 0, 0, 0.05); /* 4px */
}

.detect-word-input {
    display: flex;
    gap: 0.5rem;
    margin-top: 0.5rem;
}

.detect-word-input input {
  flex: 1;
  padding: 0.5rem 1rem;
  border-radius: 0.5rem; /* 8px */
  border: 1px solid #ccc;
  font-family: 'Pretendard';
  font-size: 1rem;
}

.detect-word-input button {
  padding: 0.5rem 1.2rem;
  background-color: #07294e;
  color: white;
  border: none;
  border-radius: 0.5rem; /* 8px */
  cursor: pointer;
  font-weight: 500;
  font-family: 'Pretendard';
  white-space: nowrap; /* 버튼 텍스트 줄바꿈 방지 */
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
  border-radius: 1.25rem; /* 20px */
  font-size: 0.8rem;
  font-family: 'Pretendard';
  display: inline-flex;
  align-items: center;
  gap: 0.3rem;
  line-height: 1;
}

.detect-tag button {
  background: none;
  border: none;
  outline: none;
  color: #a33;
  font-weight: bold;
  cursor: pointer;
  display: flex;
  align-items: center;
  padding: 0;
}

/* 반응형 디자인 */
@media (max-width: 1024px) {
    .device-change-layout {
        flex-direction: column;
        gap: 1.5rem;
    }
    
    .left-section, .right-section {
        flex: none;
        width: 100%;
    }
}

@media (max-width: 768px) {
    .device-change-form {
        gap: 1.25rem;
    }
    
    .device-change-layout {
        gap: 1.25rem;
    }
    
    .right-section {
        gap: 1.5rem;
    }
    
    .section-label {
        font-size: 1.1rem;
    }
    
    .section-description {
        font-size: 0.9rem;
    }
    
    .child-radio-option .dot {
        width: 0.75rem; /* 12px */
        height: 0.75rem; /* 12px */
    }
    
    /* 감지어 입력 부분은 가로 배치 유지 */
    .detect-word-input {
        flex-direction: row;
        gap: 0.5rem;
    }
    
    .detect-word-input button {
        align-self: stretch; /* 버튼 높이를 입력 필드와 맞춤 */
    }
}

@media (max-width: 480px) {
    .device-change-form {
        gap: 1rem;
    }
    
    .device-change-layout {
        gap: 1rem;
    }
    
    .right-section {
        gap: 1.25rem;
    }
    
    .left-section, .voice-section, .detect-word-section {
        padding: 0.75rem;
        border-radius: 0.75rem; /* 12px */
    }
    
    .section-label {
        font-size: 1rem;
    }
    
    .section-description {
        font-size: 0.85rem;
    }
    
    .child-name-list {
        gap: 0.6rem;
        margin-top: 0.75rem;
    }
    
    .child-radio-option {
        font-size: 0.9rem;
        gap: 0.5rem;
    }
    
    .child-radio-option .dot {
        width: 0.625rem; /* 10px */
        height: 0.625rem; /* 10px */
    }
    
    .voice-options {
        gap: 0.6rem;
    }
    
    .voice-option {
        font-size: 0.9rem;
    }
    
    /* 감지어 입력 부분은 가로 배치 유지하되 간격 조정 */
    .detect-word-input {
        gap: 0.4rem;
    }
    
    .detect-word-input input {
        padding: 0.4rem 0.75rem;
        font-size: 0.9rem;
    }
    
    .detect-word-input button {
        padding: 0.4rem 1rem;
        font-size: 0.9rem;
        min-width: 3rem; /* 버튼 최소 너비 설정 */
    }
    
    .detect-tag {
        padding: 0.3rem 0.6rem;
        font-size: 0.75rem;
    }
}
</style>