<template>
    <form class="password-change-form" @submit.prevent="handleSubmit">
        <!-- 현재 비밀번호 -->
        <div class="input-group">
            <label class="input-label">현재 비밀번호</label>
            <input
              type="password"
              v-model="userInfo.currentPassword"
              class="password-input"
              required
            />
        </div>
        <!-- 새로운 비밀번호 -->
         <div class="input-group">
            <label class="input-label">새로운 비밀번호</label>
            <input
              type="password"
              v-model="userInfo.newPassword"
              class="password-input"
              required
              @input="validatePasswordConfirm"
            />
        </div>
        <!-- 비밀번호 확인 -->
        <div class="input-group">
            <label class="input-label">비밀번호 확인</label>
            <input
                type="password"
                v-model="userInfo.passwordConfirm"
                class="password-input"
                :class="{ 'error': passwordConfirmError }"
                required
                @input="validatePasswordConfirm"
                @blur="validatePasswordConfirm"
            />
            <div v-if="passwordConfirmError" class="error-message">비밀번호가 다릅니다</div>
        </div>

        <!-- 저장 버튼 -->
        <div class="button-section">
            <button
                type="submit"
                class="input-submit-btn"
                :disabled="!canSubmit"
            >
                저장
            </button>
        </div>
        
        <!-- 토스트 메시지 -->
        <Toast 
          v-if="toast.show"
          :message="toast.message"
          :type="toast.type"
          :duration="toast.duration"
        />
    </form>
</template>

<script>
import axios from 'axios'
import Toast from './Toast.vue'

export default {
    name: "PasswordChangeForm",
    components: {
        Toast
    },
    data() {
        return {
            userInfo: {
                currentPassword: "",
                newPassword: "",
                passwordConfirm: ""
            },
            passwordConfirmError: false,
            // 토스트 상태
            toast: {
                show: false,
                message: '',
                type: 'success',
                duration: 2000
            }
        }
    },
    computed: {
        canSubmit() {
            // 모든 필드가 입력되고 유효성 검사를 통과해야 한다.
            return this.userInfo.currentPassword &&
                   this.userInfo.newPassword &&
                   this.userInfo.passwordConfirm &&
                   !this.passwordConfirmError &&
                   this.userInfo.newPassword === this.userInfo.passwordConfirm
        }
    },
    methods: {
        validatePasswordConfirm() {
            // 비밀번호 확인 검증
            if (this.userInfo.passwordConfirm && this.userInfo.newPassword !== this.userInfo.passwordConfirm) {
                this.passwordConfirmError = true
            } else {
                this.passwordConfirmError = false
            }
        },
        // 토스트 메시지 표시
        showToast(message, type = 'success', duration = 2000) {
            this.toast = {
                show: false, // 먼저 false로 설정
                message: '',
                type: 'success',
                duration: 3000
            };
            
            // 다음 tick에서 토스트 표시 (Vue 반응성 보장)
            this.$nextTick(() => {
                this.toast = {
                    show: true,
                    message,
                    type,
                    duration
                };
            });
        },
        async handleSubmit() {
            if (this.canSubmit) {
                console.log("비밀번호 변경 데이터:", this.userInfo)
                try {
                    await axios.put("/api/users/me/password", {
                        currentPassword: this.userInfo.currentPassword,
                        newPassword: this.userInfo.newPassword
                    })
                    
                    // 비밀번호 변경 성공 토스트 표시
                    this.showToast("비밀번호가 성공적으로 변경되었습니다!", "success")
                    
                    // 폼 초기화
                    this.userInfo.currentPassword = ""
                    this.userInfo.newPassword = ""
                    this.userInfo.passwordConfirm = ""
                    this.passwordConfirmError = false
                } catch (error) {
                    console.error("비밀번호 변경 실패")
                    // 비밀번호 변경 실패 토스트 표시
                    this.showToast("비밀번호 변경에 실패했습니다. 다시 시도해주세요.", "error")
                }   
            }
        }
    }
}
</script>

<style scoped>

.password-change-form {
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

.input-label::before{
    content: "• ";
    margin-right: 0.3rem;
}

.password-input {
  width: 100%;
  height: 3rem; /* 48px */
  padding: 0 1.5rem;
  border: 1px solid #e0e0e0;
  border-radius: 0.5rem; /* 8px */
  font-size: 1rem;
  font-family: 'Pretendard';
  background-color: white;
  transition: border-color 0.3s ease;
}

.password-input.error {
  border-color: #FF7272;
}

/* Error Message */
.error-message {
  font-size: 0.9rem;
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

.input-submit-btn {
  width: 12.5rem; /* 200px */
  height: 3.125rem; /* 50px */
  border: none;
  border-radius: 1.5625rem; /* 25px */
  background-color: #07294e;
  color: white;
  font-size: 1.1rem;
  font-weight: 600;
  font-family: 'Pretendard';
  cursor: pointer;
  transition: background-color 0.3s ease;
}

.input-submit-btn:disabled {
    background-color: #ccc;
    cursor: not-allowed;
}

/* 반응형 디자인 */
@media (max-width: 768px) {
    .password-change-form {
        gap: 1.25rem;
    }
    
    .input-group {
        gap: 0.875rem;
    }
    
    .password-input {
        height: 2.75rem; /* 44px */
        padding: 0 1.25rem;
    }
    
    .input-submit-btn {
        width: 11rem; /* 176px */
        height: 2.875rem; /* 46px */
        font-size: 1rem;
    }
}

@media (max-width: 480px) {
    .password-change-form {
        gap: 1rem;
    }
    
    .input-group {
        gap: 0.75rem;
    }
    
    .password-input {
        height: 2.5rem; /* 40px */
        padding: 0 1rem;
        font-size: 0.9rem;
    }
    
    .input-submit-btn {
        width: 100%;
        height: 2.75rem; /* 44px */
        font-size: 0.95rem;
    }
    
    .error-message {
        font-size: 0.8rem;
    }
}
</style>