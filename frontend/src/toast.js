import { ref } from 'vue'

export const toast = ref(null)
let sequence = 0

export function notify(title, hint = '') {
  toast.value = { id: ++sequence, title, hint }
}
