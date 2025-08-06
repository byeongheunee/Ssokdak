<script setup>
import { ref } from 'vue'
import MainPage from './components/MainPage.vue'
import LoginPage from './components/LoginPage.vue'
import SignupPage from './components/SignupPage.vue'
import SignupStep2 from './components/SignupStep2.vue'
import Settings from './components/Settings.vue'

const currentPage = ref('settings') // 'main', 'login', 'signup', 또는 'signup-step2'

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
  currentPage.value = 'main'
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
  if (pageName === 'main') {
    showMainPage()
  } else if (pageName === 'dashboard') {
    showDashboardPage()
  } else if (pageName === 'childInfo') {
    showChildInfoPage()
  } else if (pageName === "settings") {
    showSettingsPage()
  }
}

</script>

<template>
  <div id="app">
    <MainPage 
      v-if="currentPage === 'main'" 
      @show-login="showLoginPage"
      @show-signup="showSignupPage"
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
    <Settings
      v-if="currentPage === 'settings'"
      @navigateToPage="handlePageNavigation"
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
</style>
