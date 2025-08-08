<template>
  <div class="login-page">
    <!-- Header Component -->
    <Header :isLoggedIn="false" @navigate="handleNavigation" @login="handleLogin" @signup="handleSignup" />
    
    <!-- Login Content -->
    <div class="login-content">
             <!-- Logo Section -->
       <div class="logo-section">
         <img class="logo-image" src="/images/logo.png" alt="SSOKDAK Logo" />
       </div>
      
      <!-- Login Form -->
      <div class="login-form-container">
        <form class="login-form" @submit.prevent="handleSubmit">
          <!-- ID Input -->
          <div class="input-group">
            <input
              type="text"
              v-model="loginData.id"
              placeholder="아이디"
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
            <button type="submit" class="login-btn">로그인</button>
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

export default {
  name: 'LoginPage',
  components: {
    Header
  },
  data() {
    return {
      loginData: {
        id: '',
        password: ''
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
    handleSubmit() {
      // 로그인 처리 로직
      if (this.loginData.id && this.loginData.password) {
        console.log('로그인 시도:', this.loginData)
        // 여기에 실제 로그인 API 호출 로직 추가
        alert('로그인 기능은 아직 구현되지 않았습니다.')
      }
    },
    goToSignup() {
      // 회원가입 페이지로 이동
      this.$emit('show-signup')
    },
    findId() {
      // 아이디 찾기 기능
      console.log('아이디 찾기')
      alert('아이디 찾기 기능은 아직 구현되지 않았습니다.')
    },
    findPassword() {
      // 비밀번호 찾기 기능
      console.log('비밀번호 찾기')
      alert('비밀번호 찾기 기능은 아직 구현되지 않았습니다.')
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
  color: #e0e0e0;
  font-size: 0.9rem;
}

 /* Responsive Design */
 @media (max-width: 768px) {
   .login-content {
     padding: 1rem;
     gap: 2rem;
   }
   
   .logo-image {
     width: 120px;
     height: 120px;
   }
   
   .login-form-container {
     max-width: 500px;
   }
   
   .button-group {
     flex-direction: column;
   }
 }
 
 @media (max-width: 480px) {
   .login-content {
     padding: 1rem 0.5rem;
   }
   
   .login-form-container {
     max-width: 400px;
   }
   
   .logo-image {
     width: 100px;
     height: 100px;
   }
 }
</style>