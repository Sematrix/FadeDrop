<script setup>
import { computed, ref } from 'vue'
import { AlignLeft, Check, CircleCheck, Clock3, Eye, Link2, LockKeyhole, Plus, SlidersHorizontal, TriangleAlert } from '@lucide/vue'
import { byteLength, createMessage, formatDate, maxBytes, MessageError } from './messages'
import PasswordField from './PasswordField.vue'
import CopyButton from './CopyButton.vue'
import { copyCreatedLink } from './clipboard'
import { notify } from './toast'

const text = ref('')
const protect = ref(false)
const password = ref('')
const confirmation = ref('')
const singleUse = ref(true)
const days = ref(7)
const busy = ref(false)
const error = ref('')
const result = ref(null)
const size = computed(() => byteLength(text.value))
const excess = computed(() => size.value > maxBytes)
const mismatch = computed(() => protect.value && password.value !== confirmation.value)

function formatSize(bytes) {
  if (bytes < 1024) return bytes + ' B'
  if (bytes === maxBytes) return '1 MiB'
  return (bytes / 1024).toLocaleString('en-GB', { maximumFractionDigits: 2 }) + ' KiB'
}

function togglePassword() {
  protect.value = !protect.value
  password.value = confirmation.value = ''
  error.value = ''
}

function updateDays(event) {
  const input = event.target
  const value = input.valueAsNumber
  days.value = Number.isNaN(value) ? '' : Math.max(1, Math.min(30, Math.trunc(value)))
  // Keep the field in sync even when the previous value was already at the limit.
  input.value = days.value
}

async function submit() {
  if (busy.value || excess.value || mismatch.value) return
  if (!text.value.trim()) {
    error.value = 'Enter a message.'
    return
  }
  if (!singleUse.value && (!Number.isInteger(days.value) || days.value < 1 || days.value > 30)) {
    error.value = 'Enter a whole number of days from 1 to 30.'
    return
  }
  if (protect.value && !password.value) {
    error.value = 'Enter and confirm a password.'
    return
  }
  error.value = ''
  busy.value = true
  try {
    const pending = createMessage(text.value, singleUse.value ? null : days.value,
      protect.value ? password.value : '').then(({ fragment, expiresAt }) => ({
        link: location.origin + location.pathname + '#' + fragment,
        expiresAt,
      }))
    const copied = copyCreatedLink(pending)
    result.value = await pending
    text.value = password.value = confirmation.value = ''
    if (await copied) notify('Link copied to clipboard')
    else notify('Automatic copy unavailable', 'Use Copy link or select the link and copy it manually.')
  } catch (e) {
    error.value = e instanceof MessageError ? e.message : 'Could not create the link. Check your connection.'
  } finally {
    busy.value = false
  }
}
</script>

<template>
  <section v-if="result" class="panel narrow" aria-live="polite">
    <CircleCheck class="result-icon" />
    <h1>Your link is ready</h1>
    <p>{{ singleUse ? 'The message will be deleted the first time someone opens it.' : 'The message can be opened multiple times.' }}
      The link expires on {{ formatDate(result.expiresAt) }}.</p>
    <p v-if="protect">Send the password separately.</p>
    <p v-else>The link includes the decryption key. Share the full link only with the intended recipient.</p>
    <input class="share-link" aria-label="Share link" readonly :value="result.link" @focus="$event.target.select()" />
    <CopyButton :value="result.link" label="link" />
    <a class="subtle" href="./"><Plus /> New message</a>
  </section>

  <template v-else>
    <div class="intro">
      <h1>Create a message</h1>
      <p>Your browser encrypts every message. You choose when it disappears.</p>
    </div>
    <form novalidate class="panel" @submit.prevent="submit" @input="error = ''">
      <fieldset class="compose" :disabled="busy">
        <div class="editor">
          <label class="section-title" for="message"><AlignLeft /> Your message</label>
          <div class="writing-area" :class="{ invalid: excess }">
            <textarea id="message" v-model="text" placeholder="Type or paste your message here…"
                      required spellcheck="false" aria-describedby="size" :aria-invalid="excess" />
            <div class="meter" id="size">
              <span>{{ formatSize(size) }} / 1 MiB</span>
              <span v-if="excess" role="alert" class="error">{{ formatSize(size - maxBytes) }} over the limit</span>
              <span v-else>{{ formatSize(maxBytes - size) }} left</span>
            </div>
          </div>
        </div>

        <div class="settings">
          <h2 class="section-title"><SlidersHorizontal /> Settings</h2>
          <fieldset class="deletion">
            <legend>When should we delete it?</legend>
            <label class="choice" :class="{ selected: singleUse }">
              <input type="radio" name="expiry" v-model="singleUse" :value="true" />
              <Eye /> After the first read
              <span class="radio"><Check v-if="singleUse" /></span>
            </label>
            <label class="choice" :class="{ selected: !singleUse }">
              <input type="radio" name="expiry" v-model="singleUse" :value="false" />
              <Clock3 /> After a set time
              <span class="radio"><Check v-if="!singleUse" /></span>
            </label>
            <label v-if="!singleUse" class="days">
              Delete after
              <input type="number" inputmode="numeric" :value="days" @input="updateDays"
                     min="1" max="30" step="1" required />
              {{ days === 1 ? 'day' : 'days' }}
            </label>
          </fieldset>
          <div class="password-options">
            <button type="button" class="switch-row" role="switch" :aria-checked="protect" @click="togglePassword">
              <LockKeyhole /> Password protection <span class="switch"></span>
            </button>
            <div v-if="protect" class="passwords">
              <PasswordField v-model="password" label="Password" />
              <PasswordField v-model="confirmation" label="Confirm password" />
              <small v-if="mismatch" role="alert" class="error">Passwords do not match.</small>
              <small v-else>The recipient will need the password and the link. Send them separately.</small>
            </div>
          </div>
        </div>
      </fieldset>
      <p v-if="error" role="alert" class="form-error error">{{ error }}</p>
      <div class="actions">
        <div class="warning">
          <TriangleAlert />
          <span>All messages are automatically and permanently deleted <strong>within 30 days</strong>, even if they’re never opened.</span>
        </div>
        <button class="primary" :disabled="busy || excess || mismatch">
          <Link2 /> {{ busy ? 'Creating…' : 'Create & copy link' }}
        </button>
      </div>
    </form>
  </template>
</template>
