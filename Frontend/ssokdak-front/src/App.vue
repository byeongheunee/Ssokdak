<script setup>
import { ref } from 'vue'
import MainPage from './components/MainPage.vue'
import LoginPage from './components/LoginPage.vue'
import SignupPage from './components/SignupPage.vue'
import SignupStep2 from './components/SignupStep2.vue'
import ChildInfo from './components/ChildInfo.vue'
import Header from './components/Header.vue'
import Settings from './components/Settings.vue'

const currentPage = ref('main') // 'main', 'login', 'signup', 'signup-step2', 'child-info', 'dashboard'
const isLoggedIn = ref(true) // 로그인 상태 관리 (테스트용 true)
const pageKey = ref(0) // 페이지 강제 리렌더링을 위한 키

const showLoginPage = () => {
  currentPage.value = 'login'
}

const showSignupPage = () => {
  currentPage.value = 'signup'
}

const showSignupStep2 = () => {
  currentPage.value = 'signup-step2'
}

const showMainPage = (pageIndex = 0) => {
  console.log('showMainPage 호출됨, 현재 페이지:', currentPage.value)
  // 강제로 다른 페이지로 갔다가 메인페이지로 이동 (렌더링 강제)
  if (currentPage.value === 'main') {
    currentPage.value = 'temp'
    setTimeout(() => {
      currentPage.value = 'main'
      console.log('강제 렌더링 후 메인페이지로 이동완료')
    }, 1)
  } else {
    currentPage.value = 'main'
  }
  console.log('페이지 변경 후:', currentPage.value)
  // 메인페이지로 돌아갈 때 특정 섹션으로 스크롤하는 로직 추가 가능
}

const showChildInfoPage = () => {
  currentPage.value = 'child-info'
}

const showDashboardPage = () => {
  currentPage.value = 'dashboard'
}

const showSettingsPage = () => {
  currentPage.value = 'settings'
}


// 로그인 후 페이지 네비게이션 처리
const handlePageNavigation = (pageName) => {
  console.log('네비게이션 요청:', pageName)
  if (pageName === 'main') {
    console.log('메인페이지로 이동')
    showMainPage()
  } else if (pageName === 'dashboard') {
    console.log('대시보드로 이동')
    showDashboardPage()
  } else if (pageName === 'childInfo') {
    console.log('아기정보로 이동')
    showChildInfoPage()
  }
}
</script>

<template>
  <div id="app">
    <!-- 디버깅용 현재 페이지 표시 -->
    <div style="position: fixed; top: 10px; right: 10px; background: rgba(0,0,0,0.8); color: white; padding: 10px; border-radius: 5px; z-index: 9999; font-size: 12px;">
      현재 페이지: {{ currentPage }}
    </div>
    <MainPage 
      v-if="currentPage === 'main'" 
      :isLoggedIn="isLoggedIn"
      @show-login="showLoginPage"
      @show-signup="showSignupPage"
      @navigateToPage="handlePageNavigation"
    />
    <LoginPage 
      v-if="currentPage === 'login'" 
      @navigate-to-main="showMainPage"
      @show-signup="showSignupPage"
    />
    <SignupPage 
      v-if="currentPage === 'signup'" 
      @navigate-to-main="showMainPage"
      @show-login="showLoginPage"
      @show-signup-step2="showSignupStep2"
    />
    <SignupStep2 
      v-if="currentPage === 'signup-step2'" 
      @navigate-to-main="showMainPage"
      @show-login="showLoginPage"
    />
    <ChildInfo 
      v-if="currentPage === 'child-info'" 
      @navigateToPage="handlePageNavigation"
    />

    <Settings
      v-if="currentPage === 'settings'"
      @navigateToPage="handlePageNavigation"
    />

    <!-- 대시보드 페이지 (임시 - 나중에 실제 컴포넌트로 교체) -->
    <div v-if="currentPage === 'dashboard'" class="dashboard-placeholder">
      <Header :isLoggedIn="true" @navigateToPage="handlePageNavigation" />
      <div class="dashboard-content">
        <h1>대시보드 페이지</h1>
        <p>대시보드 컴포넌트를 개발 중입니다.</p>
      </div>
    </div>
  </div>
</template>

<style>
#app {
  min-height: 100vh;
  width: 100vw;
  margin: 0;
  padding: 0;
  overflow-x: hidden;
  overflow-y: auto;
  position: relative;
}

* {
  margin: 0;
  padding: 0;
  box-sizing: border-box;
}

html, body {
  margin: 0;
  padding: 0;
  width: 100vw;
  max-width: 100vw;
  overflow-x: hidden;
  font-family: "Pretendard", -apple-system, BlinkMacSystemFont, sans-serif;
  line-height: 1.6;
  color: #333;
}

/* 스크롤바 숨기기 (기능은 유지) */
html {
  scrollbar-width: none; /* Firefox */
  -ms-overflow-style: none; /* IE and Edge */
}

html::-webkit-scrollbar {
  display: none; /* Chrome, Safari, Opera */
}

#app {
  scrollbar-width: none; /* Firefox */
  -ms-overflow-style: none; /* IE and Edge */
}

#app::-webkit-scrollbar {
  display: none; /* Chrome, Safari, Opera */
}

/* 임시 대시보드 스타일 */
.dashboard-placeholder {
  min-height: 100vh;
  background-color: #f8f9fa;
}

.dashboard-content {
  padding: 120px 20px 40px 20px;
  text-align: center;
  max-width: 1200px;
  margin: 0 auto;
}

.dashboard-content h1 {
  font-size: 32px;
  color: #07294E;
  margin-bottom: 20px;
  font-family: 'Pretendard';
}

.dashboard-content p {
  font-size: 18px;
  color: #666;
  font-family: 'Pretendard';
}
</style>
