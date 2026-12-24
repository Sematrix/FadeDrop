// Start the write during the submit gesture, even if encryption and the API take time.
export async function copyCreatedLink(pending, browser = globalThis) {
  try {
    const clipboard = browser.navigator.clipboard
    if (clipboard?.write && browser.ClipboardItem) {
      const data = pending.then(({ link }) => new Blob([link], { type: 'text/plain' }))
      // The browser may reject the write without ever reading the promised data.
      data.catch(() => {})
      await clipboard.write([new browser.ClipboardItem({ 'text/plain': data })])
    } else {
      await clipboard.writeText((await pending).link)
    }
    return true
  } catch {
    return false
  }
}
