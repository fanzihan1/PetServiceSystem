<script setup>
defineProps({
  size: { type: [Number, String], default: 34 },
  inverted: { type: Boolean, default: false }
})
</script>

<template>
  <span
    class="mq-mark"
    :class="{ 'is-inverted': inverted }"
    :style="{ width: `${size}px`, height: `${size}px` }"
    aria-hidden="true"
  >
    <svg viewBox="0 0 40 40" fill="none" xmlns="http://www.w3.org/2000/svg">
      <!-- Architectural bathhouse arch framing a minimal paw mark -->
      <path
        d="M8 28V18C8 11.3726 13.3726 6 20 6C26.6274 6 32 11.3726 32 18V28C32 30.2091 30.2091 32 28 32H12C9.79086 32 8 30.2091 8 28Z"
        :fill="inverted ? 'rgba(255,255,255,0.14)' : '#1e5c4a'"
      />
      <circle cx="14.6" cy="18.2" r="2.2" :fill="inverted ? '#f4c84b' : '#fafaf7'" />
      <circle cx="20" cy="14.6" r="2.3" :fill="inverted ? '#f4c84b' : '#fafaf7'" />
      <circle cx="25.4" cy="18.2" r="2.2" :fill="inverted ? '#f4c84b' : '#fafaf7'" />
      <path
        d="M20 20.5C16.7 20.5 14.3 22.8 14.3 25.1C14.3 26.8 15.7 27.9 17.5 27.9C18.4 27.9 19.2 27.5 20 27.5C20.8 27.5 21.6 27.9 22.5 27.9C24.3 27.9 25.7 26.8 25.7 25.1C25.7 22.8 23.3 20.5 20 20.5Z"
        :fill="inverted ? '#fafaf7' : '#e9b424'"
      />
    </svg>
  </span>
</template>

<style scoped>
.mq-mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.mq-mark svg {
  width: 100%;
  height: 100%;
  display: block;
}
</style>
