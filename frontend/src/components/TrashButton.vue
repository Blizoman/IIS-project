<script setup lang="ts">
    defineProps<{
        // tooltip + alt text, e.g. "Remove Pavel"
        title: string
        disabled?: boolean
    }>()
</script>

<template>
    <!-- click falls through to the button -->
    <button type="button" class="trash-button" :title="title" :disabled="disabled">
        <img src="../assets/trash.svg" :alt="title" />
    </button>
</template>

<style scoped>
.trash-button {
    border: none;
    background: transparent;
    padding: 4px;
    cursor: pointer;
    opacity: 0.8;
}

.trash-button:hover {
    opacity: 1;
}

.trash-button:disabled {
    opacity: 0.4;
    cursor: not-allowed;
}

.trash-button img {
    display: block;
    width: 24px;
    height: 24px;
}
</style>
