<template>
  <form class="qna-form" @submit.prevent="handleSubmit">

    <div class="qna-card">
      <!-- 이름 & 이메일 -->
      <div class="qna-input-row">
        <div class="qna-input-group horizontal">
          <label class="name-label">이름</label>
          <input v-model="form.name" type="text" />
        </div>
        <div class="qna-input-group horizontal">
          <label class="email-label">이메일</label>
          <input v-model="form.email" type="email" />
        </div>
      </div>

      <!-- 내용 -->
      <div class="qna-textarea-group">
        <label class="content-label">내용</label>
        <textarea v-model="form.content" rows="6"></textarea>
      </div>

      <!-- 버튼 -->
      <div class="qna-submit-btn-box">
        <button type="submit" class="submit-btn">전송</button>
      </div>
    </div>

    <!-- 안내문 -->
    <p class="form-note">*Q&A 답변은 메일로 전송됩니다.</p>
  </form>
</template>

<script>
export default {
  name: "QnAForm",
  data() {
    return {
      form: {
        name: "",
        email: "",
        content: "",
      },
    };
  },
  methods: {
    handleSubmit() {
      console.log("폼 전송 내용:", this.form);
      alert("문의가 전송되었습니다.");
      // 이후 API 전송 등 로직 작성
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

.qna-input-group.horizontal {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 0.6rem;
}

.qna-input-group.horizontal label {
  width: 50px;
  font-size: 1rem;
  color: #222;
  text-align: left;
}

.qna-input-group.horizontal input {
  flex: 1;
  padding: 0.6rem 1rem;
  border-radius: 10px;
  border: 1px solid #aaa;
  font-size: 1rem;
}

.qna-textarea-group {
  display: flex;
  flex-direction: column;
  gap: 0.4rem;
  margin-bottom: 1.5rem;
}

.qna-textarea-group textarea {
  padding: 1rem;
  border-radius: 10px;
  border: 1px solid #aaa;
  resize: none;
  font-size: 1rem;
  font-family: inherit;
}

.content-label {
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

.submit-btn:hover {
  background-color: #021a33;
}

.form-note {
  font-size: 0.85rem;
  color: #555;
  margin-top: 0.5rem;
}
</style>
