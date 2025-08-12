<template>
  <form class="user-info-form" @submit.prevent="handleSubmit" v-if="userInfo">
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

    <!-- 닉네임 (readonly) -->
    <div class="input-group">
      <label class="input-label">닉네임</label>
      <input
        type="text"
        v-model="userInfo.name"
        class="info-input readonly-input"
        :class="{ 'error': nameError }"
        readonly
      />
    </div>

    <!-- 프로모션 동의 -->
    <div class="input-group">
      <label class="input-label">프로모션 정보수신 동의</label>
      <div class="promo-consent-options">
        <label class="promo-option">
            <label class="switch">
                <input type="checkbox" v-model="userInfo.promo.phone" @change="handlePhoneConsent" />
                <span class="slider"></span>
            </label>
            <span>휴대전화</span>
        </label>
        
        <label class="promo-option">
            <label class="switch">
                <input type="checkbox" v-model="userInfo.promo.email" @change="handleEmailConsent" />
                <span class="slider"></span>
            </label>
            <span>이메일</span>
        </label>
      </div>
      <div class="promo-message">
        <p>💡 <strong>프로모션 정보 수신 동의</strong>를 선택하지 않으시면 Q&A를 사용하실 수 없고, 서비스 관련 정보를 받으실 수 없습니다.</p>
      </div>
    </div>

    <!-- 저장 버튼 -->
    <div class="button-section">
      <button
        type="submit"
        class="input-submit-btn"
      >
        저장
      </button>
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

export default {
  name: 'UserInfoForm',
  components: {
    Toast
  },
  props: {
    user: {
      type: Object,
      default: null
    }
  },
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
      emailError: false,
      // 토스트 상태
      toast: {
        show: false,
        message: '',
        type: 'success',
        duration: 3000
      }
    }
  },
  mounted() {
    this.initFromProps()
  },
  watch: {
    user: {
      handler(newUser) {
        if (newUser) {
          this.initFromProps()
        }
      },
      immediate: false
    }
  },
  methods: {
    initFromProps() {
      if (!this.user) return
      const data = this.user
      this.userInfo = {
        name: data.name || '',
        email: data.email || '',
        promo: {
          phone: data?.promo?.phone || false,
          email: data?.promo?.email || false
        }
      }
    },
    handlePhoneConsent() {
      if (this.userInfo.promo.phone) {
        this.showToast('휴대전화 정보수신 동의하였습니다.', 'success')
      }
    },
    handleEmailConsent() {
      if (this.userInfo.promo.email) {
        this.showToast('이메일 정보수신 동의하였습니다.', 'success')
      }
    },
    // 토스트 메시지 표시
    showToast(message, type = 'success', duration = 3000) {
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
    async handleSubmit() {
      try {
        console.log('프로모션 동의 데이터:', this.userInfo.promo)

        // 임시 처리 (API 연결 전)
        console.log('프로모션 동의 설정 완료')
        this.showToast('프로모션 정보 수신 동의 설정이 완료되었습니다!', 'success')
      } catch (err) {
        console.error("프로모션 동의 설정 실패:", err)
        this.showToast('프로모션 동의 설정 중 오류가 발생했습니다.', 'error')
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
  position: relative;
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
  height: 3.25rem; /* 52px */
  padding: 0 1.5rem;
  border: 2px solid transparent;
  border-radius: 1rem; /* 16px */
  font-size: 1rem;
  font-family: 'Pretendard';
  background: linear-gradient(white, white) padding-box,
              linear-gradient(135deg, #f1f3f4, #e8eaed) border-box;
  transition: all 0.3s cubic-bezier(0.4, 0, 0.2, 1);
  outline: none;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1), 0 1px 2px rgba(0, 0, 0, 0.06);
}

.info-input:focus {
  background: linear-gradient(white, white) padding-box,
              linear-gradient(135deg, #07294e, #0a3a5f) border-box;
  box-shadow: 0 4px 12px rgba(7, 41, 78, 0.15), 0 2px 4px rgba(7, 41, 78, 0.1);
  transform: translateY(-1px);
}

.info-input:hover:not(:focus):not(.readonly-input) {
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.12), 0 1px 3px rgba(0, 0, 0, 0.08);
  transform: translateY(-0.5px);
}

.readonly-input {
    background: linear-gradient(#f8f9fa, #f8f9fa) padding-box,
                linear-gradient(135deg, #e9ecef, #dee2e6) border-box !important;
    color: #6b7280;
    cursor: not-allowed;
    transform: none !important;
    box-shadow: inset 0 1px 2px rgba(0, 0, 0, 0.05) !important;
}

.readonly-input:hover {
    transform: none !important;
    box-shadow: inset 0 1px 2px rgba(0, 0, 0, 0.05) !important;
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

.promo-message {
  background-color: #f8f9fa;
  border: 1px solid #e9ecef;
  border-radius: 0.5rem;
  padding: 1rem;
  margin-top: 0.5rem;
}

.promo-message p {
  margin: 0;
  font-size: 0.9rem;
  color: #495057;
  line-height: 1.5;
  font-family: 'Pretendard';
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
  border-radius: 0.75rem; /* 12px */
  background-color: #07294e;
  color: white;
  font-size: 1.1rem;
  font-weight: 600;
  font-family: 'Pretendard';
  cursor: pointer;
  transition: all 0.2s ease;
  box-shadow: 0 2px 4px rgba(7, 41, 78, 0.2);
}

.input-submit-btn:hover:not(:disabled) {
  background-color: #0a3a5f;
  transform: translateY(-1px);
  box-shadow: 0 4px 8px rgba(7, 41, 78, 0.3);
}

.input-submit-btn:disabled {
  background-color: #d1d5db;
  cursor: not-allowed;
  transform: none;
  box-shadow: none;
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
    
    .toast-message {
        padding: 0.875rem 1.25rem;
        font-size: 0.85rem;
    }
}
</style>
