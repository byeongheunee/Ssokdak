<template>
    <div class='settings-page'>
    <!-- Header Component -->
    <Header :isLoggedIn="true" @navigate="handleNavigation" @navigateToPage="handlePageNavigation" @login="handleLogin" @signup="handleSignup" />
    
    <!-- Main Content -->
    <div class="settings-content">
        <!-- Page Title -->
        <div class="page-title">
            <h1>마이페이지</h1>
        </div>
        <!-- Message content -->
        <div class="message-text">
            홍길동 님, 안녕하세요!
        </div>
        
        <!-- Content Section -->
        <div class="content-section">
            <ToggleItem title="개인정보 수정">
                <UserInfoForm/>
            </ToggleItem>

            <ToggleItem title="비밀번호 변경">
                <PasswordChangeForm/>
            </ToggleItem>

            <ToggleItem title="기기 정보 수정">
                <DeviceChangeForm />
            </ToggleItem>
        
            <ToggleItem title="FAQ">

            </ToggleItem>

            <ToggleItem title="Q&A">
            
            </ToggleItem>

            <ToggleItem title="회원탈퇴">
            
            </ToggleItem>
        </div>
        
    </div>

    </div>
</template>

<script>
import Header from './Header.vue'
import ToggleItem from './ToggleItem.vue'
import UserInfoForm from './UserInfoForm.vue'
import PasswordChangeForm from './PasswordChangeForm.vue'
import DeviceChangeForm from './DeviceChangeForm.vue'

export default {
    name: "Settings",
    components: {
        Header,
        ToggleItem,
        UserInfoForm,
        PasswordChangeForm,
        DeviceChangeForm,
    },
    data() {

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
                // 메인 페이지로 이동
                console.log('메인페이지로 이동')
            } else if (pageName === 'dashboard') {
                // 대시보드로 이동
                console.log('대시보드로 이동')
            } else if (pageName === 'settings') {
                // 설정 페이지 (현재 페이지)
                console.log('설정 페이지 - 현재 페이지입니다.')
            }
        },
        handleLogin() {
            // 로그인 처리
            console.log('Login clicked')
        },
        handleSignup() {
            // 회원가입 처리
            console.log('Signup clicked')
        }
    }
}
</script>

<style scoped>
/* Page Container */
.settings-page {
    background-color: #ffffff;
    position: absolute;
    top: 0;
    left: 0;
    right: 0;
    bottom: 0;
    width: 100%;
    height: 100%;
    margin: 0;
    padding: 0;
    overflow: hidden;
}

/* Main Container */
.settings-content {
    max-width: 1200px;
    margin: 0 auto;
    padding: 60px 60px;
    display: flex;
    flex-direction: column;
    align-items: start;
}

/* Page Title */
.page-title {
    text-align: start;
    margin-top: 30px;
    margin-bottom: 30px;
}

.page-title h1 {
    font-size: 48px;
    font-weight: 700;
    color: #000000;
    line-height: 1.2;
}

/* Message Text */
.message-text {
  font-size: 28px;
  font-weight: 500;
  color: #000000;
  text-align: start;
  margin-bottom: 30px;
  line-height: 1.4;
}

/* Content Section */
.content-section {
  background-color: #ffffff;
  border-radius: 24px;
  padding: 40px 0px;
  display: flex;
  flex-direction: column;
  align-items: center;
  max-width: 800px;
  width: 100%;
  margin: 0 auto;
}

</style>