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
            />
            <div v-if="nameError" class="error-message">*한글만 입력 가능합니다</div>
          </div>
          
          <!-- 이메일 Input -->
          <div class="input-group">
            <label class="input-label">이메일</label>
            <input
              type="email"
              v-model="signupData.email"
              placeholder=""
              class="signup-input"
              :class="{ 'error': emailError }"
              required
              @input="validateEmail"
              @blur="validateEmail"
            />
            <div v-if="emailError" class="error-message">*올바른 이메일 형식이 아닙니다</div>
          </div>
          
          <!-- 비밀번호 Input -->
          <div class="input-group">
            <label class="input-label">비밀번호</label>
            <input
              type="password"
              v-model="signupData.password"
              placeholder=""
              class="signup-input"
              required
            />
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
import { signup } from '../api/user'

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
      passwordConfirmError: false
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
             !this.passwordConfirmError &&
             this.signupData.password === this.signupData.passwordConfirm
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
      // 한글만 허용하는 정규식
      const koreanRegex = /^[가-힣\s]*$/
      if (this.signupData.name && !koreanRegex.test(this.signupData.name)) {
        this.nameError = true
      } else {
        this.nameError = false
      }
    },
    validateEmail() {
      // 이메일 형식 검증
      const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
      if (this.signupData.email && !emailRegex.test(this.signupData.email)) {
        this.emailError = true
      } else {
        this.emailError = false
      }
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