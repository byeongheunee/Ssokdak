<template>
    <form class="device-change-form" @submit.prevent="handleSubmit">
        <!-- 아이 선택 -->
        <!-- 목소리 변경 -->
        <!-- 감지어 수정 -->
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
            deviceInfo: {
                voice: "",
                detectWord: "",
                childName: "",
            }
        }
    },
    computed: {
        canSubmit() {
            // 모든 필드가 입력되고, 유효성 검사를 통과해야 한다.
        }
    },
    methods: {
        handleSubmit() {
            if (this.canSubmit) {
                console.log("기기 정보:", this.deviceInfo)
                // 기기정보 수정 API 호출
                alert("기기정보 수정이 완료되었습니다.")
                // 설정으로 이동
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