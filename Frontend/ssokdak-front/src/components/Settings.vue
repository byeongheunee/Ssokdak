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
            <ToggleItem 
                title="개인정보 조회" 
                :isOpen="openToggle === '개인정보 조회'"
                @toggle="handleToggle"
            >
                <UserInfoForm :user="userInfo"/>
            </ToggleItem>

            <ToggleItem 
                title="비밀번호 변경"
                :isOpen="openToggle === '비밀번호 변경'"
                @toggle="handleToggle"
            >
                <PasswordChangeForm/>
            </ToggleItem>

            <ToggleItem 
                title="기기 정보 수정"
                :isOpen="openToggle === '기기 정보 수정'"
                @toggle="handleToggle"
            >
                <DeviceChangeForm />
            </ToggleItem>
        
            <ToggleItem 
                title="FAQ"
                :isOpen="openToggle === 'FAQ'"
                @toggle="handleToggle"
            >
                <FaqList />
            </ToggleItem>

            <ToggleItem 
                title="Q&A"
                :isOpen="openToggle === 'Q&A'"
                @toggle="handleToggle"
            >
                <QnAForm />
            </ToggleItem>

            <ToggleItem 
                title="회원탈퇴"
                :isOpen="openToggle === '회원탈퇴'"
                @toggle="handleToggle"
            >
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
                    <button class="withdrawal-button" @click="handleWithdrawal">회원 탈퇴</button>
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
import { getUserInfo, deleteUser } from '../api/user'

export default {
    name: "Settings",
    emits: ["navigateToPage", "updateLoginState"], // App.vue로 이벤트 전달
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
            userName: "",
            userInfo: null,
            openToggle: null // 현재 열린 토글 (하나만 열리도록)
        }
    },
    async mounted() {
        await this.loadUser();
    },
    methods: {
        async loadUser() {
            try {
                const response = await getUserInfo()
                const data = response?.data || {}
                const nickname = data.nickname || data.name || ''
                this.userName = nickname
                this.userInfo = {
                    name: nickname,
                    email: data.email || '',
                    promo: {
                        phone: data?.promo?.phone ?? false,
                        email: data?.promo?.email ?? false,
                    }
                }
            } catch (error) {
                console.error('사용자 정보 로드 실패:', error)
            }
        },
        handleNavigation(pageIndex) {
            // 비로그인 상태 네비게이션 처리
            console.log('Navigate to page:', pageIndex)
            // 부모 컴포넌트(App.vue)로 네비게이션 이벤트 전달
            this.$emit('navigate', pageIndex)
        },
        handlePageNavigation(pageName) {
            // 로그인 상태 페이지 네비게이션 처리
            console.log('Navigate to page:', pageName)
            // 부모 컴포넌트(App.vue)로 네비게이션 이벤트 전달
            this.$emit('navigateToPage', pageName)
        },
        handleLogin() {
            // 로그인 처리
            console.log('Login clicked')
            // 부모 컴포넌트(App.vue)로 로그인 이벤트 전달
            this.$emit('login')
        },
        handleSignup() {
            // 회원가입 처리
            console.log('Signup clicked')
            // 부모 컴포넌트(App.vue)로 회원가입 이벤트 전달
            this.$emit('signup')
        },
        async handleWithdrawal() {
            const confirmDelete = confirm("정말 회원 탈퇴하시겠습니까? 탈퇴 후 데이터는 복구되지 않습니다.");
            if (!confirmDelete) return;

            try {
                // 실제 API 호출
                await deleteUser();
                
                // API 미연결
                console.log("회원 탈퇴 API 호출");

                alert("회원 탈퇴가 완료되었습니다.");

                // ✅ 로그아웃 처리
                localStorage.removeItem("accessToken");
                localStorage.removeItem("refreshToken");

                // ✅ App.vue에 로그인 상태 false로 변경 요청
                this.$emit("updateLoginState", false);

                // 🔹 App.vue에 메인 페이지 이동 요청
                this.$emit("navigateToPage", "main");
                 
            } catch (err) {
                console.error("회원 탈퇴 실패:", err)
                alert("회원 탈퇴 처리 중 오류가 발생하였습니다.")
            }
        },
        handleToggle(title) {
            // 같은 토글을 클릭하면 닫고, 다른 토글을 클릭하면 그것만 열기
            if (this.openToggle === title) {
                this.openToggle = null
            } else {
                this.openToggle = title
            }
        },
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
    max-width: 75rem; /* 1200px */
    margin: 0 auto;
    padding: 3.75rem 3.75rem; /* 60px 60px */
    display: flex;
    flex-direction: column;
    align-items: start;
}

/* Page Title */
.page-title {
    text-align: start;
    margin-top: 1.875rem; /* 30px */
    margin-bottom: 1.875rem; /* 30px */
}

.page-title h1 {
    font-size: 3rem; /* 48px */
    font-weight: 700;
    color: #000000;
    line-height: 1.2;
}

/* Message Text */
.message-text {
  font-size: 1.75rem; /* 28px */
  font-weight: 500;
  color: #000000;
  text-align: start;
  margin-bottom: 1.875rem; /* 30px */
  line-height: 1.4;
}

/* Content Section */
.content-section {
  background-color: #ffffff;
  border-radius: 1.5rem; /* 24px */
  padding: 2.5rem 0; /* 40px 0px */
  display: flex;
  flex-direction: column;
  align-items: center;
  max-width: 50rem; /* 800px */
  width: 100%;
  margin: 0 auto;
}



/* 회원 탈퇴 */
.withdrawal-section {
    max-width: 43.75rem; /* 700px */
    margin: 0 auto;
    padding: 2rem 1rem;
    display: flex;
    flex-direction: column;
    align-items: center;
}

.withdrawal-description {
  font-size: 1.2rem;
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
  font-size: 1rem;
}

.withdrawal-note {
  font-size: 0.95rem;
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
  outline: none;
  border-radius: 0.75rem; /* 12px */
  box-shadow: 0 0.25rem 0.375rem rgba(0,0,0,0.1); /* 4px 6px */
  cursor: pointer;
  transition: background-color 0.3s ease;
}

/* 반응형 디자인 */
@media (max-width: 1200px) {
    .settings-content {
        padding: 3rem 2rem; /* 48px 32px */
    }
}

@media (max-width: 768px) {
    .settings-content {
        padding: 2rem 1rem; /* 32px 16px */
    }
    
    .page-title h1 {
        font-size: 2.5rem; /* 40px */
    }
    
    .message-text {
        font-size: 1.5rem; /* 24px */
    }
    
    .content-section {
        padding: 2rem 0; /* 32px 0 */
        border-radius: 1rem; /* 16px */
    }
    

    

}

@media (max-width: 480px) {
    .settings-content {
        padding: 1.5rem 0.75rem; /* 24px 12px */
    }
    
    .page-title h1 {
        font-size: 2rem; /* 32px */
    }
    
    .message-text {
        font-size: 1.25rem; /* 20px */
    }
    
    .content-section {
        padding: 1.5rem 0; /* 24px 0 */
        border-radius: 0.75rem; /* 12px */
    }
    

    

    
    .withdrawal-section {
        padding: 1.5rem 0.75rem; /* 24px 12px */
    }
}
</style>