<!--
  @description Reusable title input with two-way binding and an optional required indicator.
-->
<script setup lang="ts">
    defineProps<{
        placeholder?: string
        maxlength?: number
        disabled?: boolean
        required?: boolean // shows red star at the start of the line
        size?: number // font size in px
    }>()

    const model = defineModel<string>({ required: true })
</script>

<template>
    <!-- big name input at the top of create pages -->
    <div class="title-input">
        <input
            v-model="model"
            type="text"
            class="title-input__field"
            :class="{ 'title-input__field--required': required }"
            :style="{ fontSize: `${size ?? 30}px` }"
            :placeholder="placeholder"
            :maxlength="maxlength"
            :disabled="disabled"
        />
        <span v-if="required" class="title-input__star" :style="{ fontSize: `${size ?? 28}px` }">*</span>
    </div>
</template>

<style scoped>
.title-input {
    position: relative;
}

.title-input__field {
    width: 100%;
    box-sizing: border-box;
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    background: var(--color-surface);
    color: var(--color-text);
    padding: 10px 14px;
    font: inherit;
    font-weight: 700;
}

.title-input__field--required {
    padding-left: 40px;
}

.title-input__star {
    position: absolute;
    top: 50%;
    left: 18px;
    transform: translateY(-50%);
    color: var(--color-live);
    pointer-events: none;
}
</style>
