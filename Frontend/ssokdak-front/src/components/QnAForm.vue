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
  </form>
</template>

<script>
export default {
  name: "QnAForm",
  data() {
    return {
      formData: {
        name: "",
        email: "",
        question: "",
      },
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
        this.formData.name.trim() !== "" &&
        this.isEmailValid &&
        this.formData.question.trim() !== ""
      );
    },
  },
  methods: {
    handleSubmit() {
      console.log("폼 전송 내용:", this.formData);
      alert("문의가 전송되었습니다.");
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
  border-radius: 16px;
  padding: 2rem;
  width: 100%;
  max-width: 800px;
  box-shadow: 0 2px 10px rgba(0, 0, 0, 0.03);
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
  width: 50px;
  font-size: 1rem;
  color: #222;
  text-align: left;
}

.email-group input {
  padding: 0.6rem 1rem;
  border-radius: 10px;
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
  border-radius: 10px;
  border: 1px solid #aaa;
  resize: none;
  font-size: 1rem;
  font-family: inherit;
}

.question-label {
    width: 50px;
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
  border-radius: 20px;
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
</style>
