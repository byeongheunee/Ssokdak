<script setup>
import { ref, nextTick, onMounted, onBeforeUnmount } from 'vue'
import { getUserInfo } from './api/user'
import MainPage from './components/MainPage.vue'
import LoginPage from './components/LoginPage.vue'
import SignupPage from './components/SignupPage.vue'
import SignupStep2 from './components/SignupStep2.vue'
import ChildInfo from './components/ChildInfo.vue'
import Dashboard from './components/Dashboard.vue'
import Header from './components/Header.vue'
import Settings from './components/Settings.vue'

const currentPage = ref('main') // 'main', 'login', 'signup', 'signup-step2', 'child-info', 'dashboard'
const isLoggedIn = ref(false) // 로그인 상태를 false로 변경 (로그아웃 상태)
const pageKey = ref(0) // 페이지 강제 리렌더링을 위한 키
const userName = ref('사용자') // Header에 표시할 사용자명
const mainPageRef = ref(null)

// 초기 로그인 상태 확인
const checkLoginStatus = () => {
  const accessToken = localStorage.getItem('accessToken')
  isLoggedIn.value = !!accessToken
  
  // 로그인된 사용자가 메인페이지에 있으면 childInfo로 리다이렉트
  if (isLoggedIn.value && currentPage.value === 'main') {
    currentPage.value = 'child-info'
  }
}

// 컴포넌트 마운트 시 로그인 상태 확인
const handleUnauthorized = async () => {
  // 전역 401 처리: 토큰 정리 후 로그인 페이지로 전환 (전체 리로드 없음)
  try {
    localStorage.removeItem('accessToken')
    localStorage.removeItem('refreshToken')
    localStorage.removeItem('userInfo')
    localStorage.removeItem('childrenSnapshot')
  } catch (e) {}
  isLoggedIn.value = false
  await nextTick()
  showLoginPage()
}

onMounted(() => {
  checkLoginStatus()
  // 캐시된 사용자명 있으면 우선 표시
  try {
    const cached = localStorage.getItem('userInfo')
    if (cached) {
      const parsed = JSON.parse(cached)
      if (parsed?.nickname) userName.value = parsed.nickname
    }
  } catch (e) {}

  // 로그인 상태면 서버에서 최신 사용자 정보 동기화
  if (isLoggedIn.value) {
    ;(async () => {
      try {
        const res = await getUserInfo()
        const data = res?.data || {}
        const nickname = data.nickname || data.name || '사용자'
        userName.value = nickname
        try { localStorage.setItem('userInfo', JSON.stringify({ nickname, email: data.email || '' })) } catch (e) {}
      } catch (e) {}
    })()
  }

  // 전역 401 이벤트 리스너 등록
  window.addEventListener('app:unauthorized', handleUnauthorized)
})

onBeforeUnmount(() => {
  window.removeEventListener('app:unauthorized', handleUnauthorized)
})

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
  // 로그인된 사용자는 메인페이지 접근 불가 - childInfo로 리다이렉트
  if (isLoggedIn.value) {
    currentPage.value = 'child-info'
    return
  }

  // 불필요한 더블 렌더 제거: 바로 메인으로 전환
  currentPage.value = 'main'

  // 메인페이지로 돌아갈 때 특정 섹션으로 스크롤하는 로직 추가 가능
}

const showChildInfoPage = () => {
  currentPage.value = 'child-info'
}

const showDashboardPage = (childId) => {
  localStorage.setItem('currentChildId', String(childId ?? ''))
  currentPage.value = 'dashboard'
}

const showSettingsPage = () => {
  currentPage.value = 'settings'
}


// 페이지 네비게이션 이벤트 처리
const handlePageNavigation = (pageName, payload) => {
  // 로그인된 사용자가 메인페이지로 이동하려고 하면 childInfo로 리다이렉트
  if (pageName === 'main' && isLoggedIn.value) {
    showChildInfoPage()
    return
  }

  if (pageName === 'main') {
    showMainPage()
  } else if (pageName === 'dashboard') {
    showDashboardPage(payload?.childId)
  } else if (pageName === 'childInfo') {
    showChildInfoPage()
  } else if (pageName === 'settings') {
    showSettingsPage()
  } else if (pageName === 'login') {
    showLoginPage()
  }
}

// 비로그인 상태 네비게이션 처리
const handleNavigation = (pageIndex) => {

  // 필요에 따라 비로그인 상태에서의 네비게이션 처리
}

// 로그인 처리
const handleLogin = () => {

  showLoginPage()
}

// 회원가입 처리
const handleSignup = () => {

  showSignupPage()
}

// 로그인 성공 처리
const handleLoginSuccess = () => {
  try { localStorage.removeItem('childrenSnapshot') } catch (e) {}
  isLoggedIn.value = true
  // 로그인 직후 최신 사용자 닉네임 동기화
  ;(async () => {
    try {
      const res = await getUserInfo()
      const data = res?.data || {}
      const nickname = data.nickname || data.name || '사용자'
      userName.value = nickname
      try { localStorage.setItem('userInfo', JSON.stringify({ nickname, email: data.email || '' })) } catch (e) {}
    } catch (e) {}
  })()
  // showMainPage()
  showChildInfoPage()
}

// 로그아웃 처리
const handleLogout = async () => {
  localStorage.removeItem('accessToken')
  localStorage.removeItem('refreshToken')
  localStorage.removeItem('userInfo')
  localStorage.removeItem('childrenSnapshot')
  isLoggedIn.value = false
  // 헤더가 먼저 재렌더링되도록 다음 사이클까지 대기
  await nextTick()
  showMainPage()
}

// Header에서 메인 섹션 네비게이션 요청 핸들러
const handleHeaderNavigate = async (pageIndex) => {
  if (currentPage.value !== 'main') {
    currentPage.value = 'main'
    await nextTick()
  }
  try {
    mainPageRef.value?.scrollToPage?.(pageIndex)
  } catch (e) {}
}
</script>

<template>
  <div id="app">
    <Header 
      :isLoggedIn="isLoggedIn" 
      :userName="userName" 
      @navigate="handleHeaderNavigate" 
      @navigateToPage="handlePageNavigation" 
      @login="handleLogin" 
      @signup="handleSignup" 
      @logout="handleLogout" 
    />
    <MainPage 
      v-if="currentPage === 'main'" 
      :isLoggedIn="isLoggedIn"
      ref="mainPageRef"
      @show-login="showLoginPage"
      @show-signup="showSignupPage"
      @navigate-to-page="handlePageNavigation"
      @logout="handleLogout"
    />
    <LoginPage 
      v-if="currentPage === 'login'" 
      @navigate-to-main="showMainPage"
      @show-signup="showSignupPage"
      @login-success="handleLoginSuccess"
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
      :isLoggedIn="isLoggedIn" 
      @navigate-to-page="handlePageNavigation"
      @logout="handleLogout"
    />
    <Dashboard 
      v-if="currentPage === 'dashboard'" 
      :isLoggedIn="isLoggedIn"
      @navigate-to-page="handlePageNavigation"
      @logout="handleLogout"
    />
    <Settings 
      v-if="currentPage === 'settings'" 
      @navigate-to-page="handlePageNavigation"
      @navigate="handleNavigation"
      @login="handleLogin"
      @signup="handleSignup"
      @logout="handleLogout"
      @updateLoginState="isLoggedIn = $event"
    />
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
