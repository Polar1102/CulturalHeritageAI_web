<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthSession } from '../../stores/authSession'
import GuestNavigation from './GuestNavigation.vue'
import UserNavigation from './UserNavigation.vue'

const { isAuthenticated } = useAuthSession()
const route = useRoute()
const hideGlobalNavigation = computed(() => ['recognition-card', 'recognition-graph'].includes(route.name))
</script>

<template>
  <template v-if="!hideGlobalNavigation">
    <UserNavigation v-if="isAuthenticated" />
    <GuestNavigation v-else />
  </template>
</template>
