<!-- 
    Coponent for pickin a logo for team
-->

<script setup lang="ts">
    import { ref } from 'vue';
    import { teamLogoIcon, TEAM_ICON_COUNT } from '../helpers/teamIcons';

    // index of picked team logo
    const selected = defineModel<number | null>({ required: true })

    // show available icons
    const showPicker = ref(false)

    // callback for logo option
    function pick(index: number) {
        selected.value = index
        showPicker.value = false
    }
</script>

<template>
    <div class="logo-picker">
        <!-- picked logo, click opens the picker -->
        <button
            type="button"
            class="logo-picker__circle"
            :class="{ 'logo-picker__circle--empty': selected === null }"
            aria-label="Choose team logo"
            @click="showPicker = !showPicker"
        >
            <img v-if="selected !== null" :src="teamLogoIcon(selected)" alt="" />
        </button>

        <!-- all available logos -->
        <div v-if="showPicker" class="logo-picker__options">
            <button
                v-for="i in TEAM_ICON_COUNT"
                :key="i - 1"
                type="button"
                class="logo-picker__option"
                @click="pick(i - 1)"
            >
                <img :src="teamLogoIcon(i - 1)" alt="" />
            </button>
        </div>
    </div>
</template>

<style scoped>
.logo-picker {
    width: 100%;
    max-width: 400px;
    position: relative;
}

.logo-picker__circle {
    width: 100%;
    aspect-ratio: 1;
    border-radius: 50%;
    border: 2px dashed var(--color-border);
    background: var(--color-surface);
    cursor: pointer;
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 0;
    overflow: hidden;
}

.logo-picker__circle--empty::after {
    content: '+';
    font-size: 48px;
    color: var(--color-text-muted);
}

.logo-picker__circle img {
    width: 100%;
    height: 100%;
    object-fit: contain;
}

.logo-picker__options {
    position: absolute;
    top: calc(100% + 16px);
    left: 50%;
    transform: translateX(-50%);
    display: grid;
    grid-template-columns: repeat(5, 1fr);
    gap: 16px;
    background: var(--color-surface);
    border: 1px solid var(--color-border);
    border-radius: var(--radius);
    padding: 20px;
    z-index: 1;
}

.logo-picker__option {
    width: 88px;
    height: 88px;
    border-radius: 50%;
    border: 1px solid var(--color-border);
    background: var(--color-bg);
    cursor: pointer;
    padding: 4px;
}

.logo-picker__option img {
    width: 100%;
    height: 100%;
    object-fit: contain;
}
</style>
