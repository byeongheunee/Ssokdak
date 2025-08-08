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
        title: String
    },
    data() {
        return {
            isOpen: false
        }
    },
    methods: {
        toggle() {
            this.isOpen =!this.isOpen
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
    font-size: x-large;
    color: #000000;
}

.arrow-icon {
    cursor: pointer;
    width: 40px;
    height: 40px;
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
</style>