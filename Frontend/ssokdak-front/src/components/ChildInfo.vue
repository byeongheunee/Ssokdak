<template>
  <div class="child-info-page">
    <!-- Header Component -->
    <Header :isLoggedIn="true" @navigate="handleNavigation" @navigateToPage="handlePageNavigation" @login="handleLogin" @signup="handleSignup" />
    
    <!-- Main Content -->
    <div class="main-container">
      <!-- Page Title -->
      <div class="page-title">
        <h1>안녕하세요, 김싸피님!</h1>
        <div class="title-underline"></div>
      </div>
      
      <!-- Content Section -->
      <div class="content-section">
        <!-- Angel Image -->
        <div class="angel-image-container">
          <img src="/images/baby_angel.png" alt="Baby Angel" class="angel-image" />
        </div>
        
        <!-- Message Text -->
        <div class="message-text">
          아기 전사를 기다리고 있어요
        </div>
        
        <!-- Register Button -->
        <div class="button-container">
          <button class="register-button" @click="handleRegister">
            등록하기
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script>
import Header from './Header.vue'

export default {
  name: 'ChildInfo',
  components: {
    Header
  },
  data() {
    return {
      // 향후 아기 정보 상태 관리를 위한 데이터
      hasChildInfo: false,
      childrenList: []
    }
  },
  methods: {
    handleNavigation(pageIndex) {
      // 비로그인 상태 네비게이션 처리
      console.log('Navigate to page:', pageIndex)
    },
    handlePageNavigation(pageName) {
      // 로그인 상태 페이지 네비게이션 처리
      console.log('Navigate to page:', pageName)
      if (pageName === 'main') {
        // 메인페이지로 이동
        console.log('메인페이지로 이동')
      } else if (pageName === 'dashboard') {
        // 대시보드로 이동
        console.log('대시보드로 이동')
      } else if (pageName === 'childInfo') {
        // 아기 정보 페이지 (현재 페이지)
        console.log('아기 정보 페이지 - 현재 페이지입니다')
      }
    },
    handleLogin() {
      // 로그인 처리
      console.log('Login clicked')
    },
    handleSignup() {
      // 회원가입 처리
      console.log('Signup clicked')
    },
    handleRegister() {
      // 아기 등록 버튼 클릭 시 처리
      console.log('아기 등록하기 버튼 클릭')
      // 향후 아기 등록 페이지로 이동하는 로직 추가
    }
  }
}
</script>

<style scoped>
/* Page Container */
.child-info-page {
  width: 100%;
  min-height: 100vh;
  background-color: #FEF7F5;
  font-family: 'Pretendard', -apple-system, BlinkMacSystemFont, sans-serif;
}

/* Main Container */
.main-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 60px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
}

/* Page Title */
.page-title {
  text-align: center;
  margin-bottom: 80px;
}

.page-title h1 {
  font-size: 48px;
  font-weight: 700;
  color: #07294E;
  margin: 0 0 20px 0;
  line-height: 1.2;
}

.title-underline {
  width: 460px;
  height: 4px;
  background-color: #07294E;
  margin: 0 auto;
}

/* Content Section */
.content-section {
  background-color: #FFFEF5;
  border-radius: 24px;
  padding: 80px 60px;
  box-shadow: 0 8px 32px rgba(7, 41, 78, 0.08);
  display: flex;
  flex-direction: column;
  align-items: center;
  max-width: 800px;
  width: 100%;
  margin: 0 auto;
}

/* Angel Image */
.angel-image-container {
  margin-bottom: 40px;
}

.angel-image {
  width: 280px;
  height: auto;
  object-fit: contain;
}

/* Message Text */
.message-text {
  font-size: 28px;
  font-weight: 500;
  color: #8B8B8B;
  text-align: center;
  margin-bottom: 60px;
  line-height: 1.4;
}

/* Button Container */
.button-container {
  width: 100%;
  display: flex;
  justify-content: center;
}

/* Register Button */
.register-button {
  background-color: #07294E;
  color: white;
  font-size: 20px;
  font-weight: 600;
  padding: 16px 48px;
  border: none;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.3s ease;
  box-shadow: 0 4px 16px rgba(7, 41, 78, 0.2);
}

.register-button:hover {
  background-color: #0A3B6B;
  transform: translateY(-2px);
  box-shadow: 0 6px 20px rgba(7, 41, 78, 0.3);
}

.register-button:active {
  transform: translateY(0);
  box-shadow: 0 4px 16px rgba(7, 41, 78, 0.2);
}

/* Responsive Design */
@media (max-width: 768px) {
  .main-container {
    padding: 40px 20px;
  }
  
  .page-title h1 {
    font-size: 36px;
  }
  
  .title-underline {
    width: 320px;
  }
  
  .content-section {
    padding: 60px 40px;
    margin: 0 20px;
  }
  
  .angel-image {
    width: 200px;
  }
  
  .message-text {
    font-size: 24px;
    margin-bottom: 40px;
  }
  
  .register-button {
    font-size: 18px;
    padding: 14px 40px;
  }
}

@media (max-width: 480px) {
  .page-title h1 {
    font-size: 28px;
  }
  
  .title-underline {
    width: 240px;
  }
  
  .content-section {
    padding: 40px 20px;
  }
  
  .angel-image {
    width: 160px;
  }
  
  .message-text {
    font-size: 20px;
  }
  
  .register-button {
    font-size: 16px;
    padding: 12px 32px;
  }
}
</style>