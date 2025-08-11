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
  border-radius: 0.75rem; /* 12px */
  border: 1px solid #f0f0f0;
  background-color: #fff;
  margin-bottom: 0.8rem;
  box-shadow: 0 0.0625rem 0.25rem rgba(0,0,0,0.03); /* 1px 4px */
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

.faq-answer {
  padding: 1rem;
  font-size: 0.95rem;
  color: #444;
  line-height: 1.6;
  white-space: pre-wrap;
  text-align: left;
}

/* 반응형 디자인 */
@media (max-width: 768px) {
    .faq-item {
        border-radius: 0.625rem; /* 10px */
        margin-bottom: 0.6rem;
    }
    
    .faq-question {
        padding: 0.875rem;
        font-size: 0.95rem;
    }
    
    .faq-answer {
        padding: 0.875rem;
        font-size: 0.9rem;
        line-height: 1.5;
    }
    
    .q-label {
        margin-right: 0.4rem;
        font-size: 0.95rem;
    }
}

@media (max-width: 480px) {
    .faq-item {
        border-radius: 0.5rem; /* 8px */
        margin-bottom: 0.5rem;
        box-shadow: 0 0.05rem 0.2rem rgba(0,0,0,0.03); /* 0.8px 3.2px */
    }
    
    .faq-question {
        padding: 0.75rem;
        font-size: 0.9rem;
    }
    
    .faq-answer {
        padding: 0.75rem;
        font-size: 0.85rem;
        line-height: 1.4;
    }
    
    .q-label {
        margin-right: 0.3rem;
        font-size: 0.9rem;
    }
    
    .q-text {
        font-size: 0.9rem;
    }
}
</style>
