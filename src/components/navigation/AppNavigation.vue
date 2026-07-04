<script setup>
import { useAuthSession } from '../../stores/authSession'
import GuestNavigation from './GuestNavigation.vue'
import UserNavigation from './UserNavigation.vue'

const { isAuthenticated } = useAuthSession()
</script>

<template>
  <UserNavigation v-if="isAuthenticated" />
  <GuestNavigation v-else />
</template>
