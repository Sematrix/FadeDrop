<script setup>
import { onUnmounted, watch } from 'vue'
import { Check, TriangleAlert, X } from '@lucide/vue'
import { toast } from './toast'

let timer
function dismiss() {
  toast.value = null
}
function pause() {
  clearTimeout(timer)
}
function resume() {
  pause()
  if (toast.value) timer = setTimeout(dismiss, toast.value.hint ? 7000 : 3500)
}
watch(toast, resume)
onUnmounted(pause)
</script>

<template>
  <div class="toast-region" role="status" aria-atomic="true">
    <Transition name="toast">
      <div v-if="toast" :key="toast.id" class="toast" :class="{ caution: toast.hint }"
           @mouseenter="pause" @mouseleave="resume" @focusin="pause" @focusout="resume">
        <span class="badge" aria-hidden="true"><TriangleAlert v-if="toast.hint" /><Check v-else /></span>
        <div>{{ toast.title }}<small v-if="toast.hint">{{ toast.hint }}</small></div>
        <button type="button" class="icon-button" aria-label="Dismiss notification" @click="dismiss"><X /></button>
      </div>
    </Transition>
  </div>
</template>

<style scoped>
.toast-region {
  --offset: -12px;
  position: fixed;
  inset: max(14px, env(safe-area-inset-top)) 14px auto;
  z-index: 10;
  display: grid;
  justify-items: center;
  pointer-events: none;
}
.toast {
  grid-area: 1 / 1;
  display: flex;
  align-items: center;
  gap: 12px;
  max-width: 410px;
  padding: 9px 9px 9px 14px;
  pointer-events: auto;
  border: 1px solid var(--line);
  border-radius: 16px;
  background: var(--surface);
  box-shadow: 0 12px 36px -8px #11153330, 0 3px 8px #1115330c;
  font-size: 14px;
  font-weight: 620;
  letter-spacing: -.015em;
}
.badge {
  flex: none;
  display: grid;
  place-items: center;
  width: 30px;
  height: 30px;
  background: var(--tint);
  color: var(--accent);
  border-radius: 50%;
}
.caution .badge { background: #e9ab241f; color: var(--warn); }
.badge svg { width: 17px; stroke-width: 2.5; }
small { display: block; font-weight: 450; margin-top: 2px; }
.icon-button { flex: none; }
.icon-button svg { width: 16px; }
.icon-button:hover { background: var(--tint); }
@media (max-width: 760px) {
  .toast-region {
    --offset: 12px;
    top: auto;
    bottom: calc(16px + env(safe-area-inset-bottom));
  }
}
@media (prefers-reduced-motion: no-preference) {
  .toast-enter-active, .toast-leave-active { transition: opacity .18s, transform .24s cubic-bezier(.2,.8,.2,1); }
  .toast-enter-from, .toast-leave-to { opacity: 0; transform: translateY(var(--offset)) scale(.97); }
}
</style>
