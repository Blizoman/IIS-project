<!-- 
    @description Trash icon used for removing items
-->

<script setup lang="ts">
    defineProps<{
        // message if the button is disabled
        title: string
        // if the button should be disabled
        disabled?: boolean
    }>()
</script>

<template>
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
