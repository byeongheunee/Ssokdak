<template>
    <transition name="toast">
        <div v-if="visible" class="toast" :class="type">
            {{ message }}
        </div>
    </transition>
</template>

<script>
export default {
    name: 'Toast',
    props: {
        message: {
            type: String,
            required: true
        },
        type: {
            type: String,
            default: 'success',
            validator: value => ['success', 'error', 'info'].includes(value)
        },
        duration: {
            type: Number,
            default: 3000
        }
    },
    data() {
        return {
            visible: false
        }
    },
    mounted() {
        this.show()
    },
    methods: {
        show() {
            console.log(`[TOAST COMPONENT] 표시: ${this.message} (${this.type})`); // 디버깅용 로그
            this.visible = true
            setTimeout(() => {
                console.log(`[TOAST COMPONENT] 숨김: ${this.message}`);
                this.visible = false
            }, this.duration)
        }
    }
}
</script>

<style scoped>
.toast {
    position: fixed;
    top: 20px;
    right: 20px;
    padding: 12px 20px;
    border-radius: 8px;
    color: white;
    font-weight: 500;
    z-index: 9999;
    box-shadow: 0 4px 12px rgba(0, 0, 0, 0.15);
    max-width: 300px;
    word-wrap: break-word;
}

.toast.success {
    background-color: #07294e;
}

.toast.error {
    background-color: #FF7272;
}

.toast.info {
    background-color: #2196f3;
}

/* 토스트 애니메이션 */
.toast-enter-active,
.toast-leave-active {
    transition: all 0.3s ease;
}

.toast-enter-from {
    opacity: 0;
    transform: translateX(100%);
}

.toast-leave-to {
    opacity: 0;
    transform: translateX(100%);
}
</style>
