<template>
  <div class="faq-item" :class="{ open: isOpen }">
    <button class="faq-question" @click="toggle">
      <span class="q-label">Q.</span>
      <span class="q-text">{{ question }}</span>
    </button>
    <div v-if="isOpen" class="faq-answer" v-html="answer"></div>
  </div>
</template>

<script>
export default {
  name: "FaqItem",
  props: {
    question: { type: String, required: true },
    answer: { type: String, default: "" },
  },
  data() {
    return {
      isOpen: false,
    };
  },
  methods: {
    toggle() {
      this.isOpen = !this.isOpen;
    },
  },
};
</script>

<style scoped>
.faq-item {
  border-radius: 12px;
  border: 1px solid #f0f0f0;
  background-color: #fff;
  margin-bottom: 0.8rem;
  box-shadow: 0 1px 4px rgba(0,0,0,0.03);
  overflow: hidden;
  transition: all 0.2s ease-in-out;
}

.faq-question {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 1rem;
  width: 100%;
  background: transparent;
  border: none;
  cursor: pointer;
  font-size: 1rem;
  font-weight: 500;
  text-align: left;
}

.faq-question:focus {
    outline: none;
}

.q-label {
  color: #d96559;
  font-weight: bold;
  margin-right: 0.5rem;
  flex-shrink: 0;
}

.q-text {
  flex: 1;
  color: #333;
}

/* .arrow {
  color: #333;
  transition: transform 0.2s ease;
  font-size: 2rem;
} */

/* .faq-item.open .arrow {
  transform: rotate(180deg);
} */

.faq-answer {
  padding: 1rem;
  font-size: 0.95rem;
  color: #444;
  line-height: 1.6;
  white-space: pre-wrap;
}
</style>
