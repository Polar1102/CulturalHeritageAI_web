<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { useAuthSession } from '../../stores/authSession'
import GuestNavigation from './GuestNavigation.vue'
import UserNavigation from './UserNavigation.vue'

const { isAuthenticated } = useAuthSession()
const route = useRoute()
const showUserNavigation = computed(() => isAuthenticated.value || route.name === 'profile')
</script>

<template>
  <UserNavigation v-if="showUserNavigation" />
  <GuestNavigation v-else />
</template>
