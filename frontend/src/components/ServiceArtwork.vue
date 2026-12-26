<script setup>
import { computed } from 'vue'

const props = defineProps({
  name: { type: String, default: '' },
  category: { type: String, default: '' },
  accent: { type: String, default: '' }
})

const variant = computed(() => {
  const key = `${props.name} ${props.category}`.toLowerCase()
  if (key.includes('猫')) return 'cat'
  if (key.includes('造型') || key.includes('剪') || key.includes('美容')) return 'styling'
  if (key.includes('spa') || key.includes('精油') || key.includes('奢护')) return 'spa'
  if (key.includes('修甲') || key.includes('爪') || key.includes('洁齿') || key.includes('专项')) return 'paw'
  return 'bath'
})

const bgTone = computed(() => {
  switch (variant.value) {
    case 'cat': return '#f0e6e1'
    case 'styling': return '#f6eed7'
    case 'spa': return '#dce9e3'
    case 'paw': return '#e4eaee'
    default: return '#e1eee8'
  }
})
</script>

<template>
  <div class="service-art" :style="{ backgroundColor: bgTone }" aria-hidden="true">
    <!-- Cat care: tranquil sleeping silhouette & aroma diffuser -->
    <svg v-if="variant === 'cat'" viewBox="0 0 160 120" fill="none">
      <circle cx="118" cy="36" r="18" fill="#e9b424" fill-opacity="0.28" />
      <path d="M26 92H134" stroke="#192622" stroke-opacity="0.16" stroke-width="1.5" stroke-linecap="round" />
      <!-- sleeping cat -->
      <path d="M40 90C36 74 46 56 66 56C78 56 88 61 96 69C106 72 114 80 112 90H40Z" fill="#ffffff" stroke="#192622" stroke-width="1.8" stroke-linejoin="round" />
      <path d="M51 60L47 45L61 52" fill="#ffffff" stroke="#192622" stroke-width="1.8" stroke-linejoin="round" />
      <path d="M63 55L68 42L76 55" fill="#ffffff" stroke="#192622" stroke-width="1.8" stroke-linejoin="round" />
      <path d="M54 68C56.5 70 59.5 70 62 68" stroke="#192622" stroke-width="1.7" stroke-linecap="round" />
      <path d="M67 68C69.5 70 72.5 70 75 68" stroke="#192622" stroke-width="1.7" stroke-linecap="round" />
      <path d="M111 89C123 89 127 79 119 73" stroke="#192622" stroke-width="1.8" stroke-linecap="round" />
      <!-- small aroma jar -->
      <rect x="115" y="42" width="14" height="16" rx="4" fill="#fafaf7" stroke="#1e5c4a" stroke-width="1.5" />
      <path d="M122 39C120 34 125 32 123 27" stroke="#1e5c4a" stroke-width="1.3" stroke-linecap="round" opacity="0.65" />
    </svg>

    <!-- Styling: boutique brass shears & comb -->
    <svg v-else-if="variant === 'styling'" viewBox="0 0 160 120" fill="none">
      <circle cx="82" cy="58" r="34" fill="#ffffff" fill-opacity="0.7" />
      <!-- grooming comb -->
      <g transform="rotate(-14 80 60)">
        <rect x="34" y="64" width="90" height="8" rx="3" fill="#1e5c4a" />
        <path d="M40 72V82M47 72V82M54 72V82M61 72V82M68 72V82M75 72V82M82 72V82M89 72V82M96 72V82M103 72V82M110 72V82M117 72V82" stroke="#1e5c4a" stroke-width="1.7" stroke-linecap="round" />
      </g>
      <!-- crossed shears -->
      <path d="M52 40L110 66" stroke="#192622" stroke-width="2.1" stroke-linecap="round" />
      <path d="M54 62L112 36" stroke="#192622" stroke-width="2.1" stroke-linecap="round" />
      <circle cx="46" cy="37" r="7" fill="#e9b424" fill-opacity="0.32" stroke="#192622" stroke-width="1.8" />
      <circle cx="47" cy="65" r="7" fill="#e9b424" fill-opacity="0.32" stroke="#192622" stroke-width="1.8" />
      <circle cx="81" cy="51" r="2.6" fill="#e9b424" stroke="#192622" stroke-width="1.2" />
      <path d="M122 28L124 33L129 35L124 37L122 42L120 37L115 35L120 33L122 28Z" fill="#e9b424" />
    </svg>

    <!-- Herbal SPA: apothecary drop & eucalyptus leaves -->
    <svg v-else-if="variant === 'spa'" viewBox="0 0 160 120" fill="none">
      <circle cx="80" cy="60" r="38" fill="#ffffff" fill-opacity="0.58" />
      <!-- botanical branch -->
      <path d="M44 96C56 76 74 52 108 28" stroke="#1e5c4a" stroke-width="1.8" stroke-linecap="round" />
      <ellipse cx="64" cy="64" rx="10" ry="6" transform="rotate(-38 64 64)" fill="#1e5c4a" fill-opacity="0.16" stroke="#1e5c4a" stroke-width="1.5" />
      <ellipse cx="78" cy="70" rx="11" ry="6" transform="rotate(14 78 70)" fill="#1e5c4a" fill-opacity="0.22" stroke="#1e5c4a" stroke-width="1.5" />
      <ellipse cx="82" cy="46" rx="10" ry="5.5" transform="rotate(-55 82 46)" fill="#1e5c4a" fill-opacity="0.16" stroke="#1e5c4a" stroke-width="1.5" />
      <ellipse cx="96" cy="51" rx="9" ry="5.5" transform="rotate(8 96 51)" fill="#1e5c4a" fill-opacity="0.22" stroke="#1e5c4a" stroke-width="1.5" />
      <!-- amber drop -->
      <path d="M114 58C114 58 103 72 103 80C103 86.1 107.9 91 114 91C120.1 91 125 86.1 125 80C125 72 114 58 114 58Z" fill="#e9b424" fill-opacity="0.72" stroke="#192622" stroke-width="1.6" stroke-linejoin="round" />
      <path d="M109 80C109 82.8 111 85 113.5 85.4" stroke="#ffffff" stroke-width="1.5" stroke-linecap="round" />
    </svg>

    <!-- Paw & dental care: delicate arch & paw pad -->
    <svg v-else-if="variant === 'paw'" viewBox="0 0 160 120" fill="none">
      <path d="M44 96V64C44 44.1 60.1 28 80 28C99.9 28 116 44.1 116 64V96H44Z" fill="#ffffff" fill-opacity="0.78" stroke="#192622" stroke-width="1.5" stroke-opacity="0.2" />
      <circle cx="64" cy="60" r="6.5" fill="#1e5c4a" fill-opacity="0.88" />
      <circle cx="80" cy="51" r="6.8" fill="#1e5c4a" fill-opacity="0.88" />
      <circle cx="96" cy="60" r="6.5" fill="#1e5c4a" fill-opacity="0.88" />
      <path d="M80 65C70 65 63 72 63 79C63 84 67 87.5 72.5 87.5C75.2 87.5 77.7 86.2 80 86.2C82.3 86.2 84.8 87.5 87.5 87.5C93 87.5 97 84 97 79C97 72 90 65 80 65Z" fill="#e9b424" fill-opacity="0.88" stroke="#192622" stroke-width="1.5" />
    </svg>

    <!-- Bath & Brush: ceramic soaking tub & rising foam -->
    <svg v-else viewBox="0 0 160 120" fill="none">
      <circle cx="48" cy="40" r="14" fill="#ffffff" stroke="#1e5c4a" stroke-width="1.4" stroke-opacity="0.35" />
      <circle cx="67" cy="29" r="9" fill="#ffffff" stroke="#1e5c4a" stroke-width="1.4" stroke-opacity="0.35" />
      <circle cx="96" cy="36" r="12" fill="#e9b424" fill-opacity="0.38" />
      <circle cx="112" cy="44" r="7" fill="#ffffff" stroke="#1e5c4a" stroke-width="1.4" stroke-opacity="0.35" />
      <!-- soaking foam cloud -->
      <path d="M40 60C40 53 46 48 53 48C56 42 63 38 71 38C79 38 86 42 89 49C92 47 96 46 100 46C109 46 116 52 118 60" fill="#ffffff" stroke="#192622" stroke-width="1.7" stroke-linecap="round" />
      <!-- ceramic tub -->
      <path d="M32 60H128V70C128 84.36 116.36 96 102 96H58C43.64 96 32 84.36 32 70V60Z" fill="#ffffff" stroke="#192622" stroke-width="1.8" stroke-linejoin="round" />
      <path d="M30 60H130" stroke="#1e5c4a" stroke-width="4" stroke-linecap="round" />
      <!-- feet -->
      <path d="M52 96V102M108 96V102" stroke="#192622" stroke-width="2" stroke-linecap="round" />
      <!-- tile line motif -->
      <path d="M50 77H110" stroke="#1e5c4a" stroke-opacity="0.22" stroke-width="1.5" stroke-linecap="round" />
    </svg>
  </div>
</template>

<style scoped>
.service-art {
  width: 100%;
  aspect-ratio: 4 / 3;
  border-radius: 12px;
  display: grid;
  place-items: center;
  overflow: hidden;
  transition: transform 0.3s cubic-bezier(0.22, 1, 0.36, 1);
}
.service-art svg {
  width: 82%;
  height: 82%;
}
</style>
