<script setup>
import { Copy } from '@lucide/vue'
import { notify } from './toast'

const props = defineProps({ value: String, label: String })

async function copy() {
  try {
    await navigator.clipboard.writeText(props.value)
    notify(props.label === 'link' ? 'Link copied to clipboard' : 'Message copied to clipboard')
  } catch {
    notify('Could not copy', `Select the ${props.label} and copy it manually.`)
  }
}
</script>

<template>
  <button type="button" class="primary" @click="copy">
    <Copy /> Copy {{ label }}
  </button>
</template>
