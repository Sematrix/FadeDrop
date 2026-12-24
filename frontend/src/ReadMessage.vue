<script setup>
import { onMounted, ref } from 'vue'
import { Eye, LockKeyhole, Mail, MailX, Plus } from '@lucide/vue'
import { inspectMessage, openMessage, formatDate, MessageError } from './messages'
import CopyButton from './CopyButton.vue'
import PasswordField from './PasswordField.vue'

const props = defineProps({ fragment: String })
const details = ref(null)
const password = ref('')
const content = ref(null)
const error = ref('')
const unavailable = ref(false)
const busy = ref(false)

async function load() {
  if (busy.value) return
  if (details.value?.requiresPassword && !password.value) {
    error.value = 'Enter the password to open this message.'
    return
  }
  busy.value = true
  error.value = ''
  try {
    if (details.value) {
      content.value = await openMessage(props.fragment, details.value, password.value)
    } else {
      details.value = await inspectMessage(props.fragment)
    }
  } catch (e) {
    unavailable.value = e.status === 404
    error.value = e instanceof MessageError ? e.message : 'Connection failed. Please try again.'
  } finally {
    password.value = ''
    busy.value = false
  }
}

onMounted(load)
</script>

<template>
  <section class="panel narrow" aria-live="polite">
    <template v-if="unavailable">
      <MailX class="result-icon" />
      <h1>This message is no longer available.</h1>
    </template>
    <template v-else-if="content !== null">
      <h1>Your message</h1>
      <p>{{ details.singleUse ? 'This message has been deleted from the server. Copy it before leaving this page.'
        : 'Available until ' + formatDate(details.expiresAt) + '.' }}</p>
      <pre>{{ content }}</pre>
      <CopyButton :value="content" label="message" />
    </template>
    <form novalidate v-else-if="details" @submit.prevent="load">
      <LockKeyhole v-if="details.requiresPassword" class="result-icon" /><Mail v-else class="result-icon" />
      <h1>A message for you</h1>
      <p v-if="details.singleUse">You can only open this message once. It will be deleted from the server when you open it.</p>
      <p v-else>You can open this message multiple times until it expires.</p>
      <p>The link expires on {{ formatDate(details.expiresAt) }}.</p>
      <PasswordField v-if="details.requiresPassword" v-model="password" label="Password" autocomplete="current-password" />
      <p class="error" v-if="error" role="alert">{{ error }}</p>
      <button class="primary" :disabled="busy"><Eye /> {{ busy ? 'Opening…' : 'Open message' }}</button>
    </form>
    <template v-else-if="error">
      <p class="error">{{ error }}</p>
      <button class="primary" @click="load">Try again</button>
    </template>
    <p v-else>Checking link…</p>
    <a class="subtle" href="./"><Plus /> New message</a>
  </section>
</template>
