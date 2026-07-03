import { readonly, ref } from 'vue'

const STORAGE_KEY = 'heritage-authenticated'
const isAuthenticated = ref(window.localStorage.getItem(STORAGE_KEY) === 'true')

export function useAuthSession() {
  function signIn() {
    window.localStorage.setItem(STORAGE_KEY, 'true')
    isAuthenticated.value = true
  }

  function signOut() {
    window.localStorage.removeItem(STORAGE_KEY)
    isAuthenticated.value = false
  }

  return {
    isAuthenticated: readonly(isAuthenticated),
    signIn,
    signOut,
  }
}
