<template>
  <div class="signup-step2-page">
    <!-- Header Component -->
    <Header :isLoggedIn="false" @navigate="handleNavigation" @login="handleLogin" @signup="handleSignup" />
    
    <!-- Signup Step2 Content -->
    <div class="signup-step2-content">
      <!-- Logo Section -->
      <div class="logo-section">
        <img class="logo-image" src="/images/logo.png" alt="SSOKDAK Logo" />
      </div>
      
      <!-- Signup Form -->
      <div class="signup-form-container">
        <form class="signup-form" @submit.prevent="handleSubmit">
          <!-- 이름 Input -->
          <div class="input-group">
            <label class="input-label">이름</label>
            <input
              type="text"
              v-model="signupData.name"
              placeholder=""
              class="signup-input"
              :class="{ 'error': nameError }"
              required
              @input="validateName"
              @blur="validateName"
            />
            <div v-if="nameError" class="error-message">*한글만 입력 가능합니다</div>
            <div v-if="nameCheckStatus === 'available'" class="success-message">✓ 사용 가능한 닉네임입니다</div>
            <div v-if="nameCheckStatus === 'unavailable'" class="error-message">*이미 사용 중인 닉네임입니다</div>
            <div v-if="nameCheckStatus === 'checking'" class="info-message">중복 확인 중...</div>
          </div>
          
          <!-- 이메일 Input + 인증 -->
          <div class="input-group">
            <label class="input-label">이메일</label>
            <div class="email-row">
              <input
                type="email"
                v-model="signupData.email"
                placeholder=""
                class="signup-input"
                :class="{ 'error': emailError }"
                :disabled="isEmailVerified"
                required
                @input="onEmailInput"
                @blur="validateEmail"
              />
              <button
                type="button"
                id="verify_button"
                class="verify-btn"
                :disabled="emailError || !signupData.email || isEmailSending || isEmailVerified || emailCheckStatus !== 'available'"
                @click="sendVerificationCode"
              >
                {{ isEmailVerified ? '인증완료' : (isEmailSending ? '전송 중...' : '인증번호 전송') }}
              </button>
            </div>
            <div v-if="emailError" class="error-message">*올바른 이메일 형식이 아닙니다</div>
            <div v-if="emailCheckStatus === 'available'" class="success-message">✓ 사용 가능한 이메일입니다</div>
            <div v-if="emailCheckStatus === 'unavailable'" class="error-message">*이미 사용 중인 이메일입니다</div>
            <div v-if="emailCheckStatus === 'checking'" class="info-message">중복 확인 중...</div>

            <!-- 인증 코드 입력/확인 -->
            <div v-if="isEmailSent && !isEmailVerified" class="code-row">
              <input
                type="text"
                v-model="verificationCode"
                placeholder="인증번호 입력"
                class="signup-input code-input"
              />
              <button
                type="button"
                class="verify-btn"
                :disabled="!verificationCode || isVerifying"
                @click="verifyCode"
              >
                {{ isVerifying ? '확인 중...' : '인증 확인' }}
              </button>
            </div>
          </div>
          
          <!-- 비밀번호 Input -->
          <div class="input-group">
            <label class="input-label">비밀번호</label>
            <input
              type="password"
              v-model="signupData.password"
              placeholder=""
              class="signup-input"
              :class="{ 'error': passwordError }"
              required
              @input="validatePassword"
              @blur="validatePassword"
            />
            <div v-if="passwordError" class="error-message">*비밀번호는 영문, 숫자, 특수문자(!@#$%^&*)를 포함한 8~20자여야 합니다</div>
            <div v-if="passwordValid" class="success-message">✓ 사용 가능한 비밀번호입니다</div>
          </div>
          
          <!-- 비밀번호 확인 Input -->
          <div class="input-group">
            <label class="input-label">비밀번호 확인</label>
            <input
              type="password"
              v-model="signupData.passwordConfirm"
              placeholder=""
              class="signup-input"
              :class="{ 'error': passwordConfirmError }"
              required
              @input="validatePasswordConfirm"
              @blur="validatePasswordConfirm"
            />
            <div v-if="passwordConfirmError" class="error-message">*비밀번호가 다릅니다</div>
          </div>
          
          <!-- 회원가입 버튼 -->
          <div class="button-section">
            <button 
              type="submit" 
              class="signup-submit-btn"
              :disabled="!canSubmit"
            >
              회원가입
            </button>
          </div>
        </form>
      </div>
    </div>
  </div>
</template>

<script>
import Header from './Header.vue'
import { checkEmailDuplicate, checkNicknameDuplicate, sendEmailVerification, verifyEmail, signup } from '../api/client'

export default {
  name: 'SignupStep2',
  components: {
    Header
  },
  data() {
    return {
      signupData: {
        name: '',
        email: '',
        password: '',
        passwordConfirm: ''
      },
      nameError: false,
      emailError: false,
      passwordError: false,
      passwordValid: false,
      passwordConfirmError: false,
      // 중복 체크 상태
      nameCheckStatus: '', // 'checking', 'available', 'unavailable'
      emailCheckStatus: '', // 'checking', 'available', 'unavailable'
      // 이메일 인증 상태
      isEmailSending: false,
      isEmailSent: false,
      isVerifying: false,
      isEmailVerified: false,
      verificationCode: '',
      // debounce 타이머
      nameCheckTimer: null,
      emailCheckTimer: null
    }
  },
  computed: {
    canSubmit() {
      // 모든 필드가 입력되고 유효성 검사를 통과해야 함
      return this.signupData.name && 
             this.signupData.email && 
             this.signupData.password && 
             this.signupData.passwordConfirm &&
             !this.nameError &&
             !this.emailError &&
             !this.passwordError &&
             !this.passwordConfirmError &&
             this.passwordValid &&
             this.signupData.password === this.signupData.passwordConfirm &&
             this.nameCheckStatus === 'available' &&
             this.emailCheckStatus === 'available' &&
             this.isEmailVerified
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
    validateName() {
      console.log('validateName 호출됨:', this.signupData.name)
      
      // 한글만 허용하는 정규식
      const koreanRegex = /^[가-힣\s]*$/
      if (this.signupData.name && !koreanRegex.test(this.signupData.name)) {
        console.log('한글 검증 실패')
        this.nameError = true
        this.nameCheckStatus = ''
        // 타이머가 있다면 취소
        if (this.nameCheckTimer) {
          clearTimeout(this.nameCheckTimer)
        }
      } else {
        console.log('한글 검증 통과')
        this.nameError = false
        
        // 중복 체크 로직 (debounce 적용)
        if (this.signupData.name.trim() && this.signupData.name.trim().length >= 2) {
          console.log('중복 체크 조건 만족, 타이머 설정')
          // 기존 타이머 취소
          if (this.nameCheckTimer) {
            clearTimeout(this.nameCheckTimer)
          }
          this.nameCheckTimer = setTimeout(() => {
            console.log('타이머 실행, checkNameDuplicate 호출')
            this.checkNameDuplicate()
          }, 300) // 0.3초 후 중복 체크
        } else {
          console.log('중복 체크 조건 불만족')
          this.nameCheckStatus = ''
          // 타이머가 있다면 취소
          if (this.nameCheckTimer) {
            clearTimeout(this.nameCheckTimer)
          }
        }
      }
    },
    async checkNameDuplicate() {
      if (this.nameError || !this.signupData.name.trim()) return
      
      console.log('닉네임 중복 체크 시작:', this.signupData.name.trim())
      console.log('요청할 데이터:', { nickname: this.signupData.name.trim() })
      
      try {
        this.nameCheckStatus = 'checking'
        console.log('API 호출 시작...')
        const response = await checkNicknameDuplicate(this.signupData.name.trim())
        
        console.log('닉네임 중복 체크 응답:', response)
        console.log('response.available:', response.available)
        
        if (response.available) {
          this.nameCheckStatus = 'available'
          console.log('사용 가능한 닉네임으로 설정')
        } else {
          this.nameCheckStatus = 'unavailable'
          console.log('사용 불가능한 닉네임으로 설정')
        }
      } catch (error) {
        console.error('닉네임 중복 체크 실패:', error)
        console.error('에러 상세:', error.response?.data)
        console.error('에러 상태 코드:', error.response?.status)
        this.nameCheckStatus = ''
      }
    },
    onEmailInput() {
      // 입력 중에는 인증 상태 초기화
      this.isEmailVerified = false
      this.isEmailSent = false
      this.verificationCode = ''
      this.emailCheckStatus = ''
      this.validateEmail()
    },
    validateEmail() {
      // 이메일 형식 검증
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
      if (this.signupData.email && !emailRegex.test(this.signupData.email)) {
        this.emailError = true
        this.emailCheckStatus = ''
        // 타이머가 있다면 취소
        if (this.emailCheckTimer) {
          clearTimeout(this.emailCheckTimer)
        }
      } else {
        this.emailError = false
        
        // 중복 체크 로직 (debounce 적용)
        if (this.signupData.email.trim() && this.signupData.email.includes('@') && this.signupData.email.includes('.')) {
          // 기존 타이머 취소
          if (this.emailCheckTimer) {
            clearTimeout(this.emailCheckTimer)
          }
          this.emailCheckTimer = setTimeout(() => {
            this.checkEmailDuplicate()
          }, 300) // 0.3초 후 중복 체크
        } else {
          this.emailCheckStatus = ''
          // 타이머가 있다면 취소
          if (this.emailCheckTimer) {
            clearTimeout(this.emailCheckTimer)
          }
        }
      }
    },
    async checkEmailDuplicate() {
      if (this.emailError || !this.signupData.email.trim()) return
      
      console.log('이메일 중복 체크 시작:', this.signupData.email.trim())
      
      try {
        this.emailCheckStatus = 'checking'
        const response = await checkEmailDuplicate(this.signupData.email.trim())
        
        console.log('이메일 중복 체크 응답:', response)
        
        if (response.available) {
          this.emailCheckStatus = 'available'
        } else {
          this.emailCheckStatus = 'unavailable'
        }
      } catch (error) {
        console.error('이메일 중복 체크 실패:', error)
        this.emailCheckStatus = ''
      }
    },
    async sendVerificationCode() {
      if (this.emailError || !this.signupData.email || this.emailCheckStatus !== 'available') return
      try {
        console.log('이메일 인증코드 전송 시작:', this.signupData.email)
        this.isEmailSending = true
        const response = await sendEmailVerification(this.signupData.email)
        console.log('이메일 인증코드 전송 응답:', response)
        this.isEmailSent = true
        alert('인증번호가 이메일로 전송되었습니다.')
      } catch (e) {
        console.error('인증번호 전송 실패:', e)
        console.error('에러 상세:', e.response?.data)
        console.error('에러 상태 코드:', e.response?.status)
        console.error('요청 URL:', e.config?.url)
        console.error('요청 데이터:', e.config?.data)
        alert(e?.response?.data?.message || '인증번호 전송에 실패했습니다.')
      } finally {
        this.isEmailSending = false
      }
    },
    async verifyCode() {
      if (!this.verificationCode) return
      try {
        this.isVerifying = true
        await verifyEmail(this.signupData.email, this.verificationCode)
        this.isEmailVerified = true
        alert('이메일 인증이 완료되었습니다.')
      } catch (e) {
        console.error('이메일 인증 실패:', e)
        alert(e?.response?.data?.message || '인증번호가 올바르지 않습니다.')
        this.isEmailVerified = false
      } finally {
        this.isVerifying = false
      }
    },
    validatePassword() {
      // 비밀번호 정규식: 영문, 숫자, 특수문자(!@#$%^&*) 포함한 8~20자
      const passwordRegex = /^(?=.*[A-Za-z])(?=.*\d)(?=.*[!@#$%^&*])[A-Za-z\d!@#$%^&*]{8,20}$/
      
      if (this.signupData.password && !passwordRegex.test(this.signupData.password)) {
        this.passwordError = true
        this.passwordValid = false
      } else if (this.signupData.password) {
        this.passwordError = false
        this.passwordValid = true
      } else {
        this.passwordError = false
        this.passwordValid = false
      }
      
      // 비밀번호가 변경되면 비밀번호 확인도 다시 검증
      this.validatePasswordConfirm()
    },
    validatePasswordConfirm() {
      // 비밀번호 확인 검증
      if (this.signupData.passwordConfirm && this.signupData.password !== this.signupData.passwordConfirm) {
        this.passwordConfirmError = true
      } else {
        this.passwordConfirmError = false
      }
    },
    async handleSubmit() {
      if (this.canSubmit) {
        try {
          console.log('회원가입 데이터:', this.signupData)
          
          // 백엔드 API 형식에 맞게 데이터 변환 (name -> nickname)
          const signupData = {
            email: this.signupData.email,
            password: this.signupData.password,
            nickname: this.signupData.name // name을 nickname으로 변환
          }
          
          const response = await signup(signupData)
          console.log('회원가입 성공:', response.data)
          alert('회원가입이 완료되었습니다!')
          this.$emit('show-login')
        } catch (error) {
          console.error('회원가입 실패:', error)
          let errorMessage = '회원가입에 실패했습니다.'
          
          if (error.response?.data?.message) {
            errorMessage = error.response.data.message
          } else if (error.response?.status === 409) {
            errorMessage = '이미 존재하는 이메일입니다.'
          } else if (error.response?.status === 400) {
            errorMessage = '입력 정보를 확인해주세요.'
          }
          
          alert(errorMessage)
        }
      }
    }
  },
  beforeUnmount() {
    // 컴포넌트 제거 시 타이머 정리
    if (this.nameCheckTimer) {
      clearTimeout(this.nameCheckTimer)
    }
    if (this.emailCheckTimer) {
      clearTimeout(this.emailCheckTimer)
    }
  }
}
</script>

<style scoped>
.signup-step2-page {
  min-height: 100vh;
  width: 100vw;
  display: flex;
  flex-direction: column;
}

.signup-step2-content {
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

/* Signup Form */
.signup-form-container {
  width: 100%;
  max-width: 600px;
}

.signup-form {
  display: flex;
  flex-direction: column;
  gap: 1.5rem;
}

.input-group {
  display: flex;
  flex-direction: column;
  gap: 1rem;
}

/* 이메일 행: 인풋과 버튼을 한 줄에 정렬 */
.email-row {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 10px;
  align-items: center;
}

/* 인증 코드 행: 인풋과 버튼 균형 */
.code-row {
  display: grid;
  grid-template-columns: 1fr auto;
  gap: 10px;
  align-items: center;
}

/* 인증 버튼 스타일 */
.verify-btn {
  height: 48px;
  padding: 0 16px;
  border: 1px solid #07294e;
  border-radius: 8px;
  background-color: #07294e;
  color: #fff;
  font-size: 0.95rem;
  font-weight: 600;
  font-family: 'Pretendard';
  cursor: pointer;
  transition: background-color 0.2s ease, opacity 0.2s ease;
  white-space: nowrap;
}

.verify-btn:hover:not(:disabled) {
  background-color: #0a3b6b;
}

.verify-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

/* 코드 입력칸 살짝 좁게 */
.code-input {
  padding-right: 12px;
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

.input-label::before {
  content: '';
  width: 20px;
  height: 20px;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='%23666'%3E%3Cpath d='M12 12c2.21 0 4-1.79 4-4s-1.79-4-4-4-4 1.79-4 4 1.79 4 4 4zm0 2c-2.67 0-8 1.34-8 4v2h16v-2c0-2.66-5.33-4-8-4z'/%3E%3C/svg%3E");
  background-size: contain;
  background-repeat: no-repeat;
  flex-shrink: 0;
}

.input-label:has(+ input[type="email"])::before {
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='%23666'%3E%3Cpath d='M20 4H4c-1.1 0-1.99.9-1.99 2L2 18c0 1.1.89 2 2 2h16c1.1 0 2-.9 2-2V6c0-1.1-.9-2-2-2zm0 4l-8 5-8-5V6l8 5 8-5v2z'/%3E%3C/svg%3E");
}

.input-label:has(+ input[type="password"])::before {
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='%23666'%3E%3Cpath d='M18 8h-1V6c0-2.76-2.24-5-5-5S7 3.24 7 6v2H6c-1.1 0-2 .9-2 2v10c0 1.1.9 2 2 2h12c1.1 0 2-.9 2-2V10c0-1.1-.9-2-2-2zm-6 9c-1.1 0-2-.9-2-2s.9-2 2-2 2 .9 2 2-.9 2-2 2zm3.1-9H8.9V6c0-1.71 1.39-3.1 3.1-3.1 1.71 0 3.1 1.39 3.1 3.1v2z'/%3E%3C/svg%3E");
}

.signup-input {
  width: 100%;
  height: 48px;
  padding: 0 1.5rem;
  border: 1px solid #e0e0e0;
  border-radius: 8px;
  font-size: 1rem;
  font-family: 'Pretendard';
  background-color: white;
  transition: border-color 0.3s ease;
}

.signup-input:focus {
  outline: none;
  border-color: #07294e;
  box-shadow: 0 0 0 2px rgba(7, 41, 78, 0.1);
}

.signup-input::placeholder {
  color: #9e9e9e;
}

.signup-input.error {
  border-color: #FF7272;
}

.signup-input.error:focus {
  border-color: #FF7272;
  box-shadow: 0 0 0 2px rgba(255, 114, 114, 0.1);
}

/* Error Message */
.error-message {
  font-size: 14px;
  font-weight: 300;
  color: #FF7272;
  font-family: 'Pretendard';
  text-align: left;
}

/* Success Message */
.success-message {
  font-size: 14px;
  font-weight: 300;
  color: #4CAF50;
  font-family: 'Pretendard';
  text-align: left;
}

/* Info Message */
.info-message {
  font-size: 14px;
  font-weight: 300;
  color: #2196F3;
  font-family: 'Pretendard';
  text-align: left;
}

/* Button Section */
.button-section {
  display: flex;
  justify-content: center;
  margin-top: 1.5rem;
}

.signup-submit-btn {
  width: 200px;
  height: 50px;
  border: none;
  border-radius: 25px;
  background-color: #FF6B6B;
  color: white;
  font-size: 1.1rem;
  font-weight: 600;
  font-family: 'Pretendard';
  cursor: pointer;
  transition: background-color 0.3s ease;
}

.signup-submit-btn:hover:not(:disabled) {
  background-color: #FF5252;
}

.signup-submit-btn:disabled {
  background-color: #ccc;
  cursor: not-allowed;
}

/* Responsive Design */
@media (max-width: 768px) {
  .signup-step2-content {
    padding: 1rem;
    gap: 2rem;
  }
  
  .logo-image {
    width: 120px;
    height: 120px;
  }
  
  .signup-form-container {
    max-width: 500px;
  }
  
  .signup-form {
    gap: 1.2rem;
  }
}

@media (max-width: 480px) {
  .signup-step2-content {
    padding: 1rem 0.5rem;
  }
  
  .signup-form-container {
    max-width: 400px;
  }
  
  .logo-image {
    width: 100px;
    height: 100px;
  }
  
  .signup-submit-btn {
    width: 150px;
    height: 45px;
    font-size: 1rem;
  }
  
  .input-label {
    font-size: 0.9rem;
  }
  
  .signup-input {
    height: 44px;
    font-size: 0.9rem;
  }
  
  .error-message {
    font-size: 12px;
  }
}
</style>