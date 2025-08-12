<template>
  <form class="qna-form" @submit.prevent="handleSubmit">

    <div class="qna-card">
      <!-- 이메일 -->
      <div class="email-group">
        <label class="email-label">이메일</label>
        <input v-model="formData.email" type="email" placeholder="ex) honggildong@example.com"/>
        <span v-if="formData.email && !isEmailValid" class="error-message">
          * 올바른 이메일 형식이 아닙니다.
        </span>
      </div>

      <!-- 내용 -->
      <div class="question-group">
        <label class="question-label">내용</label>
        <textarea v-model="formData.question" rows="6"></textarea>
      </div>

      <!-- 버튼 -->
      <div class="qna-submit-btn-box">
        <button type="submit" class="submit-btn" :disabled="!canSubmit">전송</button>
      </div>
    </div>

    <!-- 안내문 -->
    <p class="form-note">Q&A 답변은 메일로 전송됩니다.</p>
    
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
import Toast from './Toast.vue';

export default {
  name: "QnAForm",
  components: {
    Toast
  },
  data() {
    return {
      formData: {
        name: "",
        email: "",
        question: "",
      },
      // 토스트 상태
      toast: {
        show: false,
        message: '',
        type: 'success',
        duration: 2000
      }
    };
  },
  computed: {
    isEmailValid() {
      // 간단한 이메일 정규식 검증
      const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
      return emailPattern.test(this.formData.email);
    },

    canSubmit() {
      return (
        this.formData.email.trim() !== "" &&
        this.isEmailValid &&
        this.formData.question.trim() !== ""
      );
    },
  },
  methods: {
    // 토스트 메시지 표시
    showToast(message, type = 'success', duration = 3000) {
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
    
    handleSubmit() {
      console.log("폼 전송 내용:", this.formData);
      
      // 문의 전송 성공 토스트 표시
      this.showToast("문의가 성공적으로 전송되었습니다!", "success");
      
      // 이후 API 전송 등 로직 작성
      this.formData = { name: "", email: "", question: "" };
    },
  },
};
</script>

<style scoped>
.qna-form {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 1rem;
}

.form-title {
  font-size: 1.5rem;
  font-weight: bold;
  align-self: flex-start;
  margin-bottom: 0.5rem;
}

.qna-card {
  background-color: white;
  border: 1px solid #ccc;
  border-radius: 1rem; /* 16px */
  padding: 2rem;
  width: 100%;
  max-width: 50rem; /* 800px */
  box-shadow: 0 0.125rem 0.625rem rgba(0, 0, 0, 0.03); /* 2px 10px */
}

.qna-input-row {
  display: flex;
  gap: 2rem;
  margin-bottom: 1.5rem;
}

.email-group {
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
  margin-bottom: 1rem;
}

.email-group label {
  width: 3.125rem; /* 50px */
  font-size: 1rem;
  color: #222;
  text-align: left;
}

.email-group input {
  padding: 0.6rem 1rem;
  border-radius: 0.625rem; /* 10px */
  border: 1px solid #aaa;
  font-size: 1rem;
}

.question-group {
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
  margin-bottom: 1.5rem;
}

.question-group textarea {
  padding: 1rem;
  border-radius: 0.625rem; /* 10px */
  border: 1px solid #aaa;
  resize: none;
  font-size: 1rem;
  font-family: inherit;
}

.question-label {
    width: 3.125rem; /* 50px */
    font-size: 1rem;
    color: #222;
    text-align: left;
}

.qna-submit-btn-box {
  display: flex;
  justify-content: center;
}

.submit-btn {
  background-color: #07294e;
  color: white;
  padding: 0.6rem 2rem;
  border: none;
  border-radius: 1.25rem; /* 20px */
  font-size: 1rem;
  font-weight: 500;
  cursor: pointer;
  transition: background-color 0.3s ease;
}

.submit-btn:disabled {
  background-color: #ccc;
  cursor: not-allowed;
}

.form-note {
  font-size: 0.85rem;
  color: #555;
  margin-top: 0.5rem;
}

.error-message {
  font-size: 0.85rem;
  color: #FF7272;
  margin-top: 0.25rem;
}

/* 반응형 디자인 */
@media (max-width: 768px) {
    .qna-card {
        padding: 1.5rem;
        border-radius: 0.875rem; /* 14px */
    }
    
    .qna-input-row {
        flex-direction: column;
        gap: 1rem;
    }
    
    .email-group, .question-group {
        gap: 0.5rem;
    }
    
    .email-group input, .question-group textarea {
        padding: 0.5rem 0.875rem;
        font-size: 0.95rem;
    }
    
    .submit-btn {
        padding: 0.5rem 1.75rem;
        font-size: 0.95rem;
    }
}

@media (max-width: 480px) {
    .qna-form {
        gap: 0.875rem;
    }
    
    .qna-card {
        padding: 1.25rem;
        border-radius: 0.75rem; /* 12px */
    }
    
    .form-title {
        font-size: 1.25rem;
    }
    
    .email-group label, .question-label {
        width: auto;
        font-size: 0.9rem;
    }
    
    .email-group input, .question-group textarea {
        padding: 0.4rem 0.75rem;
        font-size: 0.9rem;
        border-radius: 0.5rem; /* 8px */
    }
    
    .submit-btn {
        width: 100%;
        padding: 0.5rem 1.5rem;
        font-size: 0.9rem;
        border-radius: 1rem; /* 16px */
    }
    
    .form-note, .error-message {
        font-size: 0.8rem;
    }
}
</style>
