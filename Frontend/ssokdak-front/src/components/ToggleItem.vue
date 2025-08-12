<template>
    <div class="toggle-item">
        <div class="toggle-header">
            <div class="title">{{ title }}</div>
            <img
                :class="{ rotated: isOpen }" 
                src="https://img.icons8.com/?size=100&id=lugYAfvKluiY&format=png&color=000000"
                alt="arrow"
                class="arrow-icon"
                @click="toggle"
            />
        </div>

        <div v-if="isOpen" class="toggle-content">
            <slot />
        </div>
    </div>
</template>
<script>

export default {
    name: 'ToggleItem',
    props: {
        title: String,
        isOpen: {
            type: Boolean,
            default: false
        }
    },
    emits: ['toggle'],
    methods: {
        toggle() {
            this.$emit('toggle', this.title)
        }
    }
}
</script>
<style scoped>
.toggle-item {
    border-bottom: 1px solid #ccc;
    padding: 1rem 0;
    width: 100%;
}

.toggle-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    width: 100%;
}
 
.title {
    font-size: 1.5rem; /* x-large 대신 명시적 크기 */
    color: #000000;
}

.arrow-icon {
    cursor: pointer;
    width: 2.5rem; /* 40px */
    height: 2.5rem; /* 40px */
    transition: transform 0.3s ease;
}

.rotated {
    transform: rotate(180deg);
}

.toggle-content {
  margin-top: 0.5rem;
  padding-left: 1rem;
  color: #555;
}

/* 반응형 디자인 */
@media (max-width: 768px) {
    .title {
        font-size: 1.25rem; /* 20px */
    }
    
    .arrow-icon {
        width: 2rem; /* 32px */
        height: 2rem; /* 32px */
    }
}

@media (max-width: 480px) {
    .toggle-item {
        padding: 0.75rem 0; /* 12px 0 */
    }
    
    .title {
        font-size: 1.125rem; /* 18px */
    }
    
    .arrow-icon {
        width: 1.75rem; /* 28px */
        height: 1.75rem; /* 28px */
    }
    
    .toggle-content {
        padding-left: 0.75rem; /* 12px */
    }
}
</style>