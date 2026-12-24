<script setup>
import { onMounted, onUnmounted, ref } from 'vue'
import { CircleHelp, Moon, Sun, X } from '@lucide/vue'
import CreateMessage from './CreateMessage.vue'
import ReadMessage from './ReadMessage.vue'
import ToastNotice from './ToastNotice.vue'
import '@fontsource-variable/inter'
import './style.css'

const themeKey = 'fadedrop.theme'
const fragment = ref(location.hash.slice(1))
const dark = ref(readTheme() === 'dark')
const help = ref(null)

function readTheme() {
  try {
    return localStorage.getItem(themeKey)
  } catch {
    return 'light'
  }
}

function toggleTheme() {
  dark.value = !dark.value
  try {
    localStorage.setItem(themeKey, dark.value ? 'dark' : 'light')
  } catch {
    // Keep the toggle usable when the browser blocks storage.
  }
}

function updateLink() {
  fragment.value = location.hash.slice(1)
}
function handleRestore(event) {
  if (event.persisted) location.reload()
}
onMounted(() => {
  window.addEventListener('hashchange', updateLink)
  window.addEventListener('pageshow', handleRestore)
})
onUnmounted(() => {
  window.removeEventListener('hashchange', updateLink)
  window.removeEventListener('pageshow', handleRestore)
})
</script>

<template>
  <div class="page" :class="{ dark }">
    <ToastNotice />
    <header>
      <nav>
        <a class="brand" href="./" aria-label="FadeDrop home"><span class="drop"></span>FadeDrop</a>
        <button type="button" class="help" @click="help.showModal()"><CircleHelp /> How it works</button>
        <button type="button" class="icon-button theme" :aria-label="dark ? 'Switch to light mode' : 'Switch to dark mode'"
                @click="toggleTheme">
          <Sun v-if="dark" /><Moon v-else />
        </button>
      </nav>
    </header>
    <main>
      <ReadMessage v-if="fragment" :key="fragment" :fragment="fragment" />
      <CreateMessage v-else />
    </main>
    <dialog ref="help" aria-labelledby="help-title" @click.self="help.close()">
      <article>
        <button type="button" class="icon-button close" aria-label="Close" @click="help.close()"><X /></button>
        <h2 id="help-title">How it works</h2>
        <h3>Write your message</h3>
        <p>Enter up to 1 MiB of text. Your browser encrypts every message before sending it.</p>
        <h3>Choose when to delete it</h3>
        <p>A single-use message is deleted on retrieval, even if the transfer fails afterwards. Choose a lifetime of 1 to 30 days to allow repeated reads.</p>
        <h3>Share the link</h3>
        <p>Without a password, the link contains the key. Anyone with the full link can read the message. If you set a password, send it separately. You cannot reset it.</p>
      </article>
    </dialog>
  </div>
</template>
