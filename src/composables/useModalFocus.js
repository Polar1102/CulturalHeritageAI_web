import { nextTick, onBeforeUnmount, watch } from 'vue'

const FOCUSABLE_SELECTOR = [
  'a[href]',
  'button:not([disabled])',
  'input:not([disabled])',
  'select:not([disabled])',
  'textarea:not([disabled])',
  '[tabindex]:not([tabindex="-1"])',
].join(',')

export function useModalFocus(isOpen, rootRef, onClose) {
  let previousFocus = null

  function focusableElements() {
    return Array.from(rootRef.value?.querySelectorAll(FOCUSABLE_SELECTOR) || []).filter(
      (element) => !element.hasAttribute('hidden') && element.getAttribute('aria-hidden') !== 'true',
    )
  }

  function onKeydown(event) {
    if (event.key === 'Escape') {
      event.preventDefault()
      onClose()
      return
    }
    if (event.key !== 'Tab') return
    const elements = focusableElements()
    if (!elements.length) return
    const first = elements[0]
    const last = elements.at(-1)
    if (event.shiftKey && document.activeElement === first) {
      event.preventDefault()
      last.focus()
    } else if (!event.shiftKey && document.activeElement === last) {
      event.preventDefault()
      first.focus()
    }
  }

  watch(isOpen, async (open) => {
    if (open) {
      previousFocus = document.activeElement
      await nextTick()
      document.addEventListener('keydown', onKeydown)
      const elements = focusableElements()
      ;(elements[0] || rootRef.value)?.focus()
      return
    }
    document.removeEventListener('keydown', onKeydown)
    previousFocus?.focus?.()
    previousFocus = null
  })

  onBeforeUnmount(() => document.removeEventListener('keydown', onKeydown))
}
