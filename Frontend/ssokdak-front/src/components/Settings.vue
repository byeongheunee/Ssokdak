<template>
    <div class='settings-page'>
    <!-- Header Component -->
    <Header :isLoggedIn="true" :userName="userName" @navigate="handleNavigation" @navigateToPage="handlePageNavigation" @login="handleLogin" @signup="handleSignup" />
    
    <!-- Main Content -->
    <div class="settings-content">
        <!-- Page Title -->
        <div class="page-title">
            <h1>마이페이지</h1>
        </div>
        <!-- Message content -->
        <div class="message-text">
            {{ userName }} 님, 안녕하세요!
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
                <FaqList />
            </ToggleItem>

            <ToggleItem title="Q&A">
                <QnAForm />
            </ToggleItem>

            <ToggleItem title="회원탈퇴">
                <div class="withdrawal-section">
                    <p class="withdrawal-description">
                        회원 탈퇴를 진행하시면, 쏙닥 서비스 이용이 즉시 종료되며 아래와 같은 내용이 적용됩니다.
                    </p>
                    <ul class="withdrawal-list">
                        <span>1. 회원 정보 및 이용 기록은 모두 삭제되며, 삭제된 데이터는 복구가 불가능합니다.</span>
                        <br>
                        <span>2. 감정 분석 이력, 대화 기록, 기기 연결 정보 등 서비스 이용 중 생성된 모든 데이터가 영구 삭제됩니다.</span>
                        <br>
                        <span>3. 동일한 계정으로 다시 가입하더라도 이전 데이터는 복원되지 않습니다.</span>
                    </ul>
                    <p class="withdrawal-note">
                        회원 탈퇴 전, 필요한 데이터가 있다면 사전에 별도로 보관해 주세요.
                    </p>
                    <button class="withdrawal-button">회원 탈퇴</button>
                </div>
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
import QnAForm from './QnAForm.vue'
import FaqList from './FaqList.vue'

export default {
    name: "Settings",
    components: {
        Header,
        ToggleItem,
        UserInfoForm,
        PasswordChangeForm,
        DeviceChangeForm,
        QnAForm,
        FaqList

    },
    data() {
        return {
            userName: '이싸피'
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
    overflow-y: auto;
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

/* 회원 탈퇴 */
.withdrawal-section {
    max-width: 700px;
    margin: 0 auto;
    padding: 2rem 1rem;
}

.withdrawal-title {
  font-size: 1.5rem;
  font-weight: 700;
  color: #222;
  margin-bottom: 1rem;
}

.withdrawal-description {
  font-size: 1.12rem;
  color: #444;
  margin-bottom: 1rem;
  line-height: 1.5;
}

.withdrawal-list {
  list-style: disc;
  padding-left: 1.2rem;
  margin-bottom: 1rem;
  color: #333;
  line-height: 1.6;
  font-size: 0.95rem;
}

.withdrawal-note {
  font-size: 1.2rem;
  color: #666;
  margin-bottom: 2rem;
}

.withdrawal-button {
  padding: 0.8rem 2rem;
  font-size: 1rem;
  font-weight: 600;
  background-color: #FF7272;
  color: white;
  border: none;
  border-radius: 12px;
  box-shadow: 0 4px 6px rgba(0,0,0,0.1);
  cursor: pointer;
  transition: background-color 0.3s ease;
}

.withdrawal-button:hover {
  background-color: #c85c56;
}

</style>