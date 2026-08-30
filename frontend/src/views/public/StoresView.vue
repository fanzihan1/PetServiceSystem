<script setup>
import { Location, Phone, Star } from '@element-plus/icons-vue'
import { stores } from '../../data/mock'
</script>
<template><div class="public-page container"><div class="page-intro compact-intro"><div class="eyebrow">OUR LOCATIONS</div><h1>找到你的<br /><em>附近门店。</em></h1><p>每家门店都配备独立护理区与经验美容师，期待和你们见面。</p></div><div class="store-list"><article v-for="store in stores" :key="store.id" class="store-card"><div class="map-placeholder"><Location /><span>{{ store.distance }}</span></div><div class="store-card-body"><div><div class="eyebrow">毛球管家 · 杭州</div><h2>{{ store.name }}</h2><p><Location />{{ store.address }}</p><p><Phone />0571-8888-2098</p></div><div class="store-rating"><Star /> {{ store.rating }}<small>{{ store.slots }}</small></div></div></article></div></div></template>
