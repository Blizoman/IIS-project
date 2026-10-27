<!--
  Form field for entered text.
-->
<script setup lang="ts">
    // define props with default values
    withDefaults(defineProps<{
        // label of the input field
        label: string
        // red star next to label (is the filed required?)
        required?: boolean
        // "(optional)" next to label
        optional?: boolean
        // how should be the form rendered (as label or as div)
        as?: 'label' | 'div'
    }>(), {
        as: 'label',
    })
</script>

<template>
    <component :is="as" class="form-field">
        <span class="form-field__label">
            {{ label }}
            <span v-if="required" class="form-field__required">*</span>
            <span v-if="optional" class="form-field__optional">(optional)</span>
        </span>
        <!-- SLOT - the input itself -->
        <slot />
    </component>
</template>

<style scoped>
.form-field {
    display: flex;
    flex-direction: column;
    gap: 6px;
}

.form-field__label {
    font-size: 14px;
    font-weight: 600;
    color: var(--color-text-muted);
}

.form-field__required {
    color: var(--color-live);
}

.form-field__optional {
    font-weight: 400;
    font-style: italic;
}

.form-field :deep(input),
.form-field :deep(textarea) {
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    background: var(--color-bg);
    color: var(--color-text);
    padding: 10px 14px;
    font: inherit;
}

.form-field :deep(textarea) {
    resize: vertical;
    min-height: 90px;
}
</style>
