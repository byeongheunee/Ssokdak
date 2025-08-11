<template>
    <form class="device-change-form" @submit.prevent="handleSubmit">
        <!-- 좌우 배치 -->
        <div class="device-change-layout">
            <!-- 왼쪽 -->
            <!-- 아이 선택 -->
            <div class="left-section">
                <label class="section-label">아이 선택</label>
                <p class="section-description">수정을 원하는 기기의 아이 이름을 선택해주세요</p>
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
                        <label class="voice-option" v-for="voice in voiceOptions" :key="voice.value">
                            <input
                                type="radio"
                                v-model="deviceInfo.voice"
                                :value="voice.value"
                                @change="onVoiceChange(voice)"
                                :disabled="savingVoice"
                            />
                            {{ voice.label }}
                            
                            <span
                                class="voice-icon"
                                title="클릭하면 목소리를 미리 들어볼 수 있습니다."
                                @click.stop="playVoice(voice.value)"
                            >
                                🔊
                            </span>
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
                            :placeholder="deviceInfo.childId ? '감지어를 입력하세요.' : '먼저 아이를 선택하세요.'"
                            :disabled="!deviceInfo.childId || addingWord"
                        />
                        <button type="button" @click="addDetectWord" :disabled="!deviceInfo.childId || addingWord">
                            {{ addingWord ? '등록 중...' : '등록' }}
                        </button>
                    </div>
                    <div class="detect-word-list">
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
    </form>
</template>

<script>
import axios from 'axios';

export default {
    name: "DeviceChangeForm",
    data() {
        return {
            // 테스트(false) / 실서비스(true) 전환
            apiEnabled: false,

            children: [],    // { childId, childName }
            voiceOptions: [
                { label: "남자 목소리", value: "male" },
                { label: "여자 목소리", value: "female" },
            ],
            // 샘플 미리듣기(테스트 모드 : /public/audio 경로 권장)
            voiceSamples: {
                male: "/audio/male-sample.wav",
                female: "/audio/female-sample.wav",
            },
            deviceInfo: {
                voice: "",    
                detectWord: [],    // {detectWordId, word}
                childName: "",
                childId: null,
            },
            newDetectWord: "",
            savingVoice: false,
            addingWord: false,
        }
    },
    async created() {
        if (this.apiEnabled) {
            try {
                const res = axios.get("/api/children");
                this.children = res.data.map((item) => ({
                    childId: item.childId,
                    childName: item.childName
                }));
            } catch (err) {
            console.error("아이 목록 불러오기 실패:", err);
            }
        } else {
            // ✅ 테스트 모드 더미 데이터
            this.children = [
                { childId: 1, childName: "김싸피" },
                { childId: 2, childName: "김이진" },
                { childId: 3, childName: "김사연" },
            ]
        }
    },
    methods: {
        // 아이 선택하면
        async selectChild(child) {
            this.deviceInfo.childName = child.childName
            this.deviceInfo.childId = child.childId

            if (this.apiEnabled) {
                try {
                    // 해당 아이 기기 설정 중 감지어 불러오기
                    const res = await axios.get(`/api/children/${child.childId}/detect-words`)
                    // 응답 : {detectWordId, word}
                    this.deviceInfo.detectWord = res.data || [];

                    // 현재 목소리 불러오기 엔드포인트가 있다면 같이 세팅
                    const voiceRes = await axios.get(`/api/children/${child.childId}/voice`);
                    this.deviceInfo.voice = voiceRes.data.voice;
                } catch (err) {
                    console.error("아이 데이터 불러오기 실패:", err);
                    this.deviceInfo.detectWord = [];
                    this.deviceInfo.voice = "";
                }
            } else {
                // 테스트 모드
                if (child.childId === 1) {
                    this.deviceInfo.detectWord = [
                        { detectWordId: 11, word: "위험" },
                        { detectWordId: 12, word: "아파" },
                    ];
                    this.deviceInfo.voice = "boy";
                } else if (child.childId === 2) {
                    this.deviceInfo.detectWord = [{ detectWordId: 21, word: "그만" }];
                    this.deviceInfo.voice = "girl";
                } else {
                    this.deviceInfo.detectWord = [];
                    this.deviceInfo.voice = "";
                }
            }
        },
        // 목소리 변경
        async onVoiceChange(voice) {
            // 아이를 선택하지 않고 목소리를 선택했다면
            if (!this.deviceInfo.childId) {
                alert("먼저 아이를 선택해주세요.");
                this.deviceInfo.voice = "";
                return;
            }

            const preVoice = this.deviceInfo.voice;    // 현재 선택된 값
            const ok = window.confirm(
                `"${voice.label}"로 변경할까요?`
            );

            if (!ok) {
                // 사용자가 취소 -> 이전 값으로 복원
                this.deviceInfo.voice = preVoice;
                return;
            }

            if (this.apiEnabled) {
                try {
                    this.savingVoice = true;
                    // API 호출
                    await axios.put(`/api/children/${this.deviceInfo.childId}/voice`, {
                        voice: voice.value
                    });
                    alert("목소리가 변경되었습니다.");
                } catch (err) {
                    console.error("목소리 변경 실패:", err);
                    // 실패 시 이전 값으로 복원
                    this.deviceInfo.voice = preVoice;
                } finally {
                    this.savingVoice = false;
                }
            } else {
                // 테스트 모드
                console.log(`[TEST] voice -> ${voice.value}`);
                this.deviceInfo.voice = voice.value;
                alert("목소리 변경")
            }
        },
        // 감지어 추가
        async addDetectWord() {
            const word = this.newDetectWord.trim();

            if (!word) return;

            if (!this.deviceInfo.childId) {
                alert("아이를 먼저 선택해주세요.");
                return;
            }

            if (this.apiEnabled) {
                try {
                    this.addDetectWord = true;
                    const { data } = await axios.post(
                        `/api/children/${this.deviceInfo.childId}/detect-words`,
                        { word }
                    );
                    // 응답 예
                    this.deviceInfo.detectWord.push({ detectWordId: data.detectWordId, word });
                    this.newDetectWord = "";
                } catch (err) {
                    console.error("감지어 등록 실패:", err);
                } finally {
                    this.addingWord = false;
                }
            } else {
                // 테스트 모드
                const fakeId = Date.now();
                this.deviceInfo.detectWord.push({ detectWordId: fakeId, word });
                this.newDetectWord = "";
                console.log(`[TEST] add detect word: ${word} (id=${fakeId})`);
            }
        },
        // 감지어 삭제
        async removeDetectWord(detectWordId, idx) {
            if (detectWordId == null) return;

            if (this.apiEnabled) {
                try {
                    await axios.delete(`/api/detect-words/${detectWordId}`);
                    this.deviceInfo.detectWord.splice(idx, 1);
                } catch (err) {
                    console.error("감지어 삭제 실패:", err);
                }
            } else {
                // 테스트 모드
                console.log(`[TEST] remove detect word id=${detectWordId}`);
                this.deviceInfo.detectWord.splice(idx, 1);
            }
        },
        // 예시 음성 출력
        async playVoice(voiceType) {
            try {
                // 테스트 모드
                const url = this.voiceSamples[voiceType];
                const audio = new Audio(url);
                await audio.play();
            } catch (err) {
                console.error("음성 재생 실패:", err);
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
    gap: 0.6rem;
    font-size: 1rem;
    color: #333;
}

.voice-icon {
    font-size: 1.2rem;
    cursor: pointer;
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
    
    .detect-word-input {
        flex-direction: column;
        gap: 0.75rem;
    }
    
    .detect-word-input button {
        align-self: flex-start;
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
    
    .detect-word-input input {
        padding: 0.4rem 0.75rem;
        font-size: 0.9rem;
    }
    
    .detect-word-input button {
        padding: 0.4rem 1rem;
        font-size: 0.9rem;
    }
    
    .detect-tag {
        padding: 0.3rem 0.6rem;
        font-size: 0.75rem;
    }
}
</style>