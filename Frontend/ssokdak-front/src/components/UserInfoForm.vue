<template>
  <form class="user-info-form" @submit.prevent="handleSubmit">
    <!-- 이메일 (readonly) -->
    <div class="input-group">
      <label class="input-label">이메일</label>
      <input
        type="email"
        v-model="userInfo.email"
        class="info-input readonly-input"
        :class="{ 'error': emailError }"
        readonly
      />
    </div>

    <!-- 이름 -->
    <div class="input-group">
      <label class="input-label">이름</label>
      <input
        type="text"
        v-model="userInfo.name"
        class="info-input"
        :class="{ 'error': nameError }"
        required
        @input="validateName"
      />
      <div v-if="nameError" class="error-message">*한글만 입력 가능합니다</div>
    </div>

    <!-- 프로모션 동의 -->
    <div class="input-group">
      <label class="input-label">프로모션 정보수신 동의</label>
      <div class="promo-consent-options">
        <label class="promo-option">
            <label class="switch">
                <input type="checkbox" v-model="userInfo.promo.phone" />
                <span class="slider"></span>
            </label>
            <span>휴대전화</span>
        </label>
        
        <label class="promo-option">
            <label class="switch">
                <input type="checkbox" v-model="userInfo.promo.email" />
                <span class="slider"></span>
            </label>
            <span>이메일</span>
        </label>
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
import axios from "axios"

export default {
  name: 'UserInfoForm',
  data() {
    return {
      userInfo: {
        name: '',
        email: '',
        promo: {
          phone: false,
          email: false
        }
      },
      nameError: false,
      emailError: false
    }
  },
  computed: {
    canSubmit() {
        // 모든 필드가 입력되고 유효성 검사를 통과해야 함
        return this.userInfo.name &&
               !this.nameError
    }
  },
  mounted() {
    this.fetchUserInfo()
  },
  methods: {
    async fetchUserInfo() {
      try {
        const res = await axios.get("/api/users/me")
        const data = res.data

        this.userInfo = {
          name: data.nickname,
          email: data.email,
        }
      } catch (err) {
        console.error("사용자 정보 불러오기 실패:", err)
      }
    },
    validateName() {
        // 한글만 허용하는 정규식
        const koreanRegex = /^[가-힣\s]*$/
        if (this.userInfo.name && !koreanRegex.test(this.userInfo.name)) {
            this.nameError = true
        } else {
            this.nameError = false
        }
    },
    async handleSubmit() {
      if (this.canSubmit) {
        try {
          console.log('개인정보 데이터:', this.userInfo)
          await axios.put("/api/users/me", this.userInfo)    // 업데이트 API 호출
          alert('개인정보 수정이 완료되었습니다!')
        } catch (err) {
          console.error("개인정보 수정 실패:", err)
        }
      }
    }
  }
}
</script>

<style scoped>

.user-info-form {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.input-group {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

.input-label {
  font-size: 1rem;
  font-weight: 500;
  color: #333;
  font-family: 'Pretendard';
  display: flex;
  align-items: center;
  gap: 0.3rem;
}

.input-label::before{
    content: "• ";
    margin-right: 0.3rem;
}

.info-input {
  width: 100%;
  height: 3rem; /* 48px */
  padding: 0 1.5rem;
  border: 1px solid #e0e0e0;
  border-radius: 0.5rem; /* 8px */
  font-size: 1rem;
  font-family: 'Pretendard';
  background-color: white;
  transition: border-color 0.3s ease;
}

.readonly-input {
    background-color: #9a9a9a;
}

.readonly-input:focus {
    outline: none;
}

.switch {
  position: relative;
  display: inline-block;
  width: 3.125rem; /* 50px */
  height: 1.75rem; /* 28px */
}

.switch input {
  opacity: 0;
  width: 0;
  height: 0;
}

/* 슬라이더 트랙 */
.slider {
  position: absolute;
  cursor: pointer;
  background-color: #ccc;
  border-radius: 2.125rem; /* 34px */
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  transition: 0.4s;
}

/* 슬라이더 동그라미 */
.slider::before {
  position: absolute;
  content: "";
  height: 1.375rem; /* 22px */
  width: 1.375rem; /* 22px */
  left: 0.1875rem; /* 3px */
  bottom: 0.1875rem; /* 3px */
  background-color: white;
  border-radius: 50%;
  transition: 0.4s;
}

/* 체크됐을 때 배경색 변경 */
input:checked + .slider {
  background-color: #07294e;
}

/* 체크됐을 때 동그라미 이동 */
input:checked + .slider::before {
  transform: translateX(1.375rem); /* 22px */
}

.promo-consent-options {
  display: flex;
  gap: 2rem;
  align-items: center;
  flex-wrap: wrap; /* 줄바꿈도 대응 가능 */
}

.promo-option {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  font-size: 1rem;
  font-family: 'Pretendard';
  color: #333;
}


/* Error Message */
.error-message {
  font-size: 0.875rem; /* 14px */
  font-weight: 300;
  color: #FF7272;
  font-family: 'Pretendard';
  text-align: left;
}

/* Button Section */
.button-section {
  display: flex;
  justify-content: center;
  margin-top: 1.5rem;
}

.input-submit-btn {
  width: 12.5rem; /* 200px */
  height: 3.125rem; /* 50px */
  border: none;
  border-radius: 1.5625rem; /* 25px */
  background-color: #07294e;
  color: white;
  font-size: 1.1rem;
  font-weight: 600;
  font-family: 'Pretendard';
  cursor: pointer;
  transition: background-color 0.3s ease;
}

.input-submit-btn:hover:not(:disabled) {
  background-color: #07294e;
}

.input-submit-btn:disabled {
  background-color: #ccc;
  cursor: not-allowed;
}

/* 반응형 디자인 */
@media (max-width: 768px) {
    .user-info-form {
        gap: 1.25rem;
    }
    
    .input-group {
        gap: 0.875rem;
    }
    
    .info-input {
        height: 2.75rem; /* 44px */
        padding: 0 1.25rem;
    }
    
    .promo-consent-options {
        gap: 1.5rem;
    }
    
    .input-submit-btn {
        width: 11rem; /* 176px */
        height: 2.875rem; /* 46px */
        font-size: 1rem;
    }
}

@media (max-width: 480px) {
    .user-info-form {
        gap: 1rem;
    }
    
    .input-group {
        gap: 0.75rem;
    }
    
    .info-input {
        height: 2.5rem; /* 40px */
        padding: 0 1rem;
        font-size: 0.9rem;
    }
    
    .promo-consent-options {
        gap: 1rem;
        flex-direction: column;
        align-items: flex-start;
    }
    
    .input-submit-btn {
        width: 100%;
        height: 2.75rem; /* 44px */
        font-size: 0.95rem;
    }
    
    .switch {
        width: 2.75rem; /* 44px */
        height: 1.5rem; /* 24px */
    }
    
    .slider::before {
        height: 1.125rem; /* 18px */
        width: 1.125rem; /* 18px */
    }
    
    input:checked + .slider::before {
        transform: translateX(1.125rem); /* 18px */
    }
}
</style>
