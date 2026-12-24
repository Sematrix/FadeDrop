<script setup>
import { ref } from 'vue'
import { Eye, EyeOff } from '@lucide/vue'

const password = defineModel({ type: String, required: true })
defineProps({ label: String, autocomplete: { type: String, default: 'new-password' } })
const visible = ref(false)
</script>

<template>
  <div class="password-field">
    <input v-model="password" :aria-label="label" :placeholder="label" required
           :autocomplete="autocomplete" :type="visible ? 'text' : 'password'" />
    <button class="icon-button" type="button" :aria-label="visible ? 'Hide password' : 'Show password'"
            @click="visible = !visible">
      <EyeOff v-if="visible" /><Eye v-else />
    </button>
  </div>
</template>
