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
            <div v-if="passwordConfirmError" class="error-message">*비밀번호가 다릅니다</div>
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
    </form>
</template>

<script>
import axios from 'axios'

export default {
    name: "PasswordChangeForm",
    data() {
        return {
            userInfo: {
                currentPassword: "",
                newPassword: "",
                passwordConfirm: ""
            },
            passwordConfirmError: false,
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
        async handleSubmit() {
            if (this.canSubmit) {
                console.log("비밀번호 변경 데이터:", this.userInfo)
                try {
                    await axios.put("/api/users/me/password", {
                        password: this.userInfo.newPassword
                    })
                    alert("비밀번호가 변경되었습니다!")
                    // 초기의 설정 페이지가 보여진다.
                    this.userInfo.currentPassword = ""
                    this.userInfo.newPassword = ""
                    this.userInfo.passwordConfirm = ""
                } catch (error) {
                    console.error("비밀번호 변경 실패")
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