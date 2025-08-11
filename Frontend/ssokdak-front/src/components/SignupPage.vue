<template>
  <div class="signup-page">
    <!-- Header Component -->
    <Header :isLoggedIn="false" @navigate="handleNavigation" @login="handleLogin" @signup="handleSignup" />
    
    <!-- Signup Content -->
    <div class="signup-content">
      <!-- Logo Section -->
      <div class="logo-section">
        <img class="logo-image" src="/images/logo.png" alt="SSOKDAK Logo" />
      </div>
      
      <!-- Agreement Form -->
      <div class="agreement-form-container">
        <!-- Agreement Items -->
        <div class="agreement-section">
          <!-- 개별 동의 항목들 -->
          <div class="individual-agreements">
            <!-- 전체 동의 -->
            <div class="agreement-item all-agree">
              <div class="checkbox-text-wrapper">
                <input 
                  type="checkbox" 
                  id="agreeAll" 
                  v-model="allAgreed" 
                  @change="toggleAllAgreement"
                  class="agreement-checkbox"
                />
                <label for="agreeAll" class="checkbox-label">
                  <svg v-if="allAgreed" class="check-icon" viewBox="0 0 24 24">
                    <path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/>
                  </svg>
                </label>
                <span class="agreement-title">전체 동의하기</span>
              </div>
              <p class="agreement-description">
                실명 인증된 아이디로 가입, 위치기반서비스 이용약관(선택), 이벤트 · 혜택 정보 수신(선택) 동의를 포함합니다.
              </p>
            </div>
            <!-- 쏙닥 이용약관 -->
            <div class="agreement-item">
              <div class="checkbox-wrapper">
                <input 
                  type="checkbox" 
                  id="termsOfService" 
                  v-model="agreements.termsOfService"
                  @change="updateAllAgreement"
                  class="agreement-checkbox"
                />
                <label for="termsOfService" class="checkbox-label">
                  <svg v-if="agreements.termsOfService" class="check-icon" viewBox="0 0 24 24">
                    <path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/>
                  </svg>
                </label>
              </div>
              <div class="agreement-content">
                <div class="agreement-title-row">
                  <span class="agreement-title">쏙닥 이용약관</span>
                  <span class="required-tag">[필수]</span>
                </div>
              </div>
            </div>

            <!-- 상세 내용 박스 -->
            <div class="agreement-detail-box">
              <!-- 실제 이용약관 내용이 들어갈 부분 -->
            </div>

            <!-- 개인정보 수집 및 이용 -->
            <div class="agreement-item">
              <div class="checkbox-wrapper">
                <input 
                  type="checkbox" 
                  id="privacyPolicy" 
                  v-model="agreements.privacyPolicy"
                  @change="updateAllAgreement"
                  class="agreement-checkbox"
                />
                <label for="privacyPolicy" class="checkbox-label">
                  <svg v-if="agreements.privacyPolicy" class="check-icon" viewBox="0 0 24 24">
                    <path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/>
                  </svg>
                </label>
              </div>
              <div class="agreement-content">
                <div class="agreement-title-row">
                  <span class="agreement-title">개인정보 수집 및 이용</span>
                  <span class="required-tag">[필수]</span>
                </div>
              </div>
            </div>

            <!-- 상세 내용 박스 -->
            <div class="agreement-detail-box">
              <!-- 개인정보 수집 및 이용 내용이 들어갈 부분 -->
            </div>

            <!-- 개인정보 수집 및 이용 (선택) -->
            <div class="agreement-item">
              <div class="checkbox-wrapper">
                <input 
                  type="checkbox" 
                  id="privacyPolicyOptional" 
                  v-model="agreements.privacyPolicyOptional"
                  @change="updateAllAgreement"
                  class="agreement-checkbox"
                />
                <label for="privacyPolicyOptional" class="checkbox-label">
                  <svg v-if="agreements.privacyPolicyOptional" class="check-icon" viewBox="0 0 24 24">
                    <path d="M9 16.17L4.83 12l-1.42 1.41L9 19 21 7l-1.41-1.41z"/>
                  </svg>
                </label>
              </div>
              <div class="agreement-content">
                <div class="agreement-title-row">
                  <span class="agreement-title">개인정보 수집 및 이용</span>
                  <span class="optional-tag">[선택]</span>
                </div>
                <div class="agreement-subtitle-container">
                  <p class="agreement-subtitle">· 이벤트 · 혜택 정보 수신</p>
                </div>
              </div>
            </div>

            <!-- 상세 내용 박스 -->
            <div class="agreement-detail-box">
              <!-- 개인정보 수집 및 이용 (선택) 내용이 들어갈 부분 -->
            </div>
          </div>
        </div>
        
        <!-- 다음 버튼 -->
        <div class="button-section">
          <button 
            class="next-btn" 
            :disabled="!canProceed"
            @click="goToNextStep"
          >
            다음
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import Header from './Header.vue'

export default {
  name: 'SignupPage',
  components: {
    Header
  },
  data() {
    return {
      allAgreed: false,
      agreements: {
        termsOfService: false,
        privacyPolicy: false,
        privacyPolicyOptional: false
      }
    }
  },
  computed: {
    canProceed() {
      // 필수 항목들이 모두 동의되었는지 확인
      return this.agreements.termsOfService && this.agreements.privacyPolicy
    }
  },
  methods: {
    handleNavigation(pageIndex) {
      // 메인페이지로 이동하면서 해당 섹션으로 스크롤
      this.$emit('navigate-to-main', pageIndex)
    },
    handleLogin() {
      // 로그인 페이지로 이동
      this.$emit('show-login')
    },
    handleSignup() {
      // 이미 회원가입 페이지에 있으므로 아무것도 하지 않음
    },
    toggleAllAgreement() {
      // 전체 동의 체크박스가 변경될 때
      this.agreements.termsOfService = this.allAgreed
      this.agreements.privacyPolicy = this.allAgreed
      this.agreements.privacyPolicyOptional = this.allAgreed
    },
    updateAllAgreement() {
      // 개별 체크박스가 변경될 때 전체 동의 상태 업데이트
      this.allAgreed = this.agreements.termsOfService && 
                      this.agreements.privacyPolicy && 
                      this.agreements.privacyPolicyOptional
    },
    goToNextStep() {
      if (this.canProceed) {
        // 다음 단계로 이동 (두 번째 회원가입 페이지)
        this.$emit('show-signup-step2')
      }
    }
  }
}
</script>

<style scoped>
.signup-page {
  min-height: 100vh;
  width: 100vw;
  display: flex;
  flex-direction: column;
  background-color: #ffffff;
}

.signup-content {
  flex: 1;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  padding: 2rem;
  width: 100%;
  gap: 3rem;
  padding-top: 6rem;
}

/* Logo Section */
.logo-section {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1rem;
}

.logo-image {
  width: 150px;
  height: 150px;
  object-fit: contain;
}

/* Agreement Form */
.agreement-form-container {
  width: 100%;
  max-width: 600px;
  display: flex;
  flex-direction: column;
  gap: 2rem;
}

.agreement-section {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

/* Agreement Items */
.agreement-item {
  display: flex;
  align-items: flex-start;
  gap: 1rem;
  padding: 0.5rem 0;
}

.all-agree {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  width: 100%;
}

.all-agree-content {
  width: 100%;
}

.individual-agreements {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

/* Checkbox Styling */
.checkbox-wrapper {
  position: relative;
  display: flex;
  align-items: center;
}

.checkbox-text-wrapper {
  display: flex;
  align-items: center;
  gap: 1rem;
}

.agreement-checkbox {
  display: none;
}

.checkbox-label {
  width: 24px;
  height: 24px;
  border: 2px solid #e0e0e0;
  border-radius: 4px;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.3s ease;
  background-color: white;
  flex-shrink: 0;
}

.agreement-checkbox:checked + .checkbox-label {
  background-color: #07294e;
  border-color: #07294e;
}

.check-icon {
  width: 16px;
  height: 16px;
  fill: white;
}

/* Agreement Content */
.agreement-content {
  flex: 1;
}

.agreement-title {
  font-size: 1.1rem;
  font-weight: 600;
  color: #333;
  font-family: 'Pretendard';
}

.all-agree .agreement-title {
  font-size: 1.3rem;
  font-weight: 700;
}

.agreement-description {
  text-align: left;
  margin-top: 0.5rem;
  margin-bottom: 0;
  font-size: 0.9rem;
  color: #666;
  line-height: 1.4;
  font-family: 'Pretendard';
}

.agreement-title-row {
  display: flex;
  align-items: center;
  gap: 0.5rem;
  line-height: 1.5;
}

.required-tag {
  font-size: 0.8rem;
  color: #ff4757;
  font-weight: 500;
}

.optional-tag {
  font-size: 0.8rem;
  color: #07294e;
  font-weight: 500;
}

.agreement-subtitle-container {
  width: 100%;
  text-align: left;
}

.agreement-subtitle {
  margin-top: 0.3rem;
  font-size: 0.9rem;
  color: #666;
  font-family: 'Pretendard';
}

/* Agreement Detail Box */
.agreement-detail-box {
  height: 120px;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  background-color: #f8f9fa;
  margin: 0.5rem 0 1rem 0;
  padding: 1rem;
  overflow-y: auto;
}

/* Button Section */
.button-section {
  display: flex;
  justify-content: center;
  margin-top: 1rem;
}

.next-btn {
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

.next-btn:hover:not(:disabled) {
  background-color: #0a3a5f;
}

.next-btn:disabled {
  background-color: #ccc;
  cursor: not-allowed;
}

/* Responsive Design */
@media (max-width: 768px) {
  .signup-content {
    padding: 1rem;
    gap: 1.5rem;
  }
  
  .logo-image {
    width: 120px;
    height: 120px;
  }
  
  .agreement-form-container {
    max-width: 500px;
  }
  
  .agreement-item.all-agree {
    padding: 0.5rem 0;
  }
  
  .agreement-detail-box {
    height: 100px;
  }
}

@media (max-width: 480px) {
  .signup-content {
    padding: 1rem 0.5rem;
  }
  
  .agreement-form-container {
    max-width: 400px;
  }
  
  .logo-image {
    width: 100px;
    height: 100px;
  }
  
  .next-btn {
    width: 150px;
    height: 45px;
    font-size: 1rem;
  }
}
</style>