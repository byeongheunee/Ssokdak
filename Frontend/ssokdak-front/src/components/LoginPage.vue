<template>
  <div class="login-page">
    <!-- Header Component -->
    <Header :isLoggedIn="false" @navigate="handleNavigation" @login="handleLogin" @signup="handleSignup" />
    
    <!-- Toast Component -->
    <Toast 
      v-if="toast.show" 
      :message="toast.message" 
      :type="toast.type" 
      :duration="toast.duration"
    />
    
    <!-- Login Content -->
    <div class="login-content">
             <!-- Logo Section -->
       <div class="logo-section">
         <img class="logo-image" src="/images/logo.png" alt="SSOKDAK Logo" />
       </div>
      
      <!-- Login Form -->
      <div class="login-form-container">
        <form class="login-form" @submit.prevent="handleSubmit">
          <!-- Email Input -->
          <div class="input-group">
            <input
              type="email"
              v-model="loginData.email"
              placeholder="이메일"
              class="login-input"
              required
            />
          </div>
          
          <!-- Password Input -->
          <div class="input-group">
            <input
              type="password"
              v-model="loginData.password"
              placeholder="비밀번호"
              class="login-input"
              required
            />
          </div>
          
          <!-- Login Buttons -->
          <div class="button-group">
            <button type="button" class="signup-btn" @click="goToSignup">회원가입</button>
            <button type="submit" class="login-btn" :disabled="isLoading">
              {{ isLoading ? '로그인 중...' : '로그인' }}
            </button>
          </div>
        </form>
        
        <!-- Find Links -->
        <div class="find-links">
          <a href="#" @click.prevent="findId" class="find-link">아이디 찾기</a>
          <span class="divider">|</span>
          <a href="#" @click.prevent="findPassword" class="find-link">비밀번호 찾기</a>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import Header from './Header.vue'
import Toast from './Toast.vue'
import { login } from '../api/user'

export default {
  name: 'LoginPage',
  components: {
    Header,
    Toast
  },
  data() {
    return {
      loginData: {
        email: '',
        password: ''
      },
      isLoading: false,
      // Toast 상태
      toast: {
        show: false,
        message: '',
        type: 'success',
        duration: 3000
      }
    }
  },
  methods: {
    handleNavigation(pageIndex) {
      // 메인페이지로 이동하면서 해당 섹션으로 스크롤
      this.$emit('navigate-to-main', pageIndex)
    },
    handleLogin() {
      // 이미 로그인 페이지에 있으므로 아무것도 하지 않음
    },
    handleSignup() {
      // 헤더에서 회원가입 버튼 클릭 시 호출
      this.$emit('show-signup')
    },
    async handleSubmit() {
      // 로그인 처리 로직
      // 기존 토큰이 남아 있을 경우 충돌 방지를 위해 제거
      try {
        localStorage.removeItem('accessToken')
        localStorage.removeItem('refreshToken')
      } catch (e) {}
      if (this.loginData.email && this.loginData.password) {
        this.isLoading = true
        try {

          
          const response = await login({
            email: this.loginData.email,
            password: this.loginData.password
          })
          

          
          // 토큰 저장
          if (response.data.accessToken) {
            localStorage.setItem('accessToken', response.data.accessToken)
            localStorage.setItem('refreshToken', response.data.refreshToken)
            
            this.showToast('로그인에 성공했습니다!', 'success')
            
            // 즉시 페이지 이동
            this.$emit('login-success')
            this.$emit('navigate-to-main', 0)
          }
        } catch (error) {
          console.error('로그인 실패:', error)
          let errorMessage = '로그인에 실패했습니다.'
          
          if (error.response?.data?.message) {
            errorMessage = error.response.data.message
          } else if (error.response?.status === 401) {
            errorMessage = '이메일 또는 비밀번호가 올바르지 않습니다.'
          } else if (error.response?.status === 404) {
            errorMessage = '존재하지 않는 사용자입니다.'
          }
          
          this.showToast(errorMessage, 'error')
        } finally {
          this.isLoading = false
        }
      }
    },
    goToSignup() {
      // 회원가입 페이지로 이동
      this.$emit('show-signup')
    },
    findId() {
      // 아이디 찾기 기능
      console.log('아이디 찾기')
      this.showToast('아이디 찾기 기능은 아직 구현되지 않았습니다.', 'info')
    },
    findPassword() {
      // 비밀번호 찾기 기능
      console.log('비밀번호 찾기')
      this.showToast('비밀번호 찾기 기능은 아직 구현되지 않았습니다.', 'info')
    },
    showToast(message, type = 'success', duration = 3000) {
      this.toast = {
        show: true,
        message,
        type,
        duration
      }
      
      // Toast가 사라진 후 상태 초기화
      setTimeout(() => {
        this.toast.show = false
      }, duration + 100) // 애니메이션 시간 고려
    }
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  width: 100vw;
  display: flex;
  flex-direction: column;
  background-color: #ffffff;
}

 .login-content {
   flex: 1;
   display: flex;
   flex-direction: column;
   justify-content: center;
   align-items: center;
   padding: 2rem;
   width: 100%;
   gap: 2rem;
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
 
 /* Login Form */
 .login-form-container {
   width: 100%;
   max-width: 600px;
 }

.login-form {
  display: flex;
  flex-direction: column;
  gap: 1rem;
  margin-bottom: 1.5rem;
}

.input-group {
  width: 80%;
  margin-left: auto;
  margin-right: auto;
}

 .login-input {
   width: 100%;
   height: 48px;
   padding: 0 1.5rem;
   border: 1px solid #e0e0e0;
   border-radius: 8px;
   font-size: 1.1rem;
   font-family: 'Pretendard', sans-serif;
   background-color: white;
   transition: border-color 0.3s ease;
 }

.login-input:focus {
  outline: none;
  border-color: #07294e;
  box-shadow: 0 0 0 2px rgba(7, 41, 78, 0.1);
}

.login-input::placeholder {
  color: #9e9e9e;
}

 /* Button Group */
 .button-group {
   display: flex;
   gap: 1rem;
   margin-top: 0.5rem;
   width: 80%;
   margin-left: auto;
   margin-right: auto;
 }
 
 .signup-btn {
   flex: 1;
   height: 48px;
   border: 1px solid #07294e;
   border-radius: 8px;
   background-color: transparent;
   color: #07294e;
   font-size: 1.1rem;
   font-weight: 500;
   font-family: 'Pretendard';
   cursor: pointer;
   transition: all 0.3s ease;
 }
 
 .signup-btn:hover {
   background-color: #f5f5f5;
 }
 
 .login-btn {
   flex: 1;
   height: 48px;
   border: none;
   border-radius: 8px;
   background-color: #07294e;
   color: white;
   font-size: 1.1rem;
   font-weight: 500;
   font-family: 'Pretendard', sans-serif;
   cursor: pointer;
   transition: background-color 0.3s ease;
 }

.login-btn:hover {
  background-color: #0a3a5f;
}

.login-btn:disabled {
  background-color: #cccccc;
  cursor: not-allowed;
}

/* Find Links */
.find-links {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 0.5rem;
  margin-top: 1rem;
}

.find-link {
  color: #9e9e9e;
  text-decoration: none;
  font-size: 0.9rem;
  font-family: 'Pretendard', sans-serif;
  transition: color 0.3s ease;
}

.find-link:hover {
  color: #07294e;
}

.divider {
  color: #9e9e9e;
  font-size: 0.9rem;
}
</style>