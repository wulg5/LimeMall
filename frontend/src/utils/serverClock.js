export function createServerClock() {
  let serverTime = Date.now()
  let sampledAt = performance.now()

  return {
    sync(epochMs) {
      if (!Number.isFinite(epochMs) || epochMs <= 0) return
      serverTime = epochMs
      sampledAt = performance.now()
    },
    now() {
      return serverTime + performance.now() - sampledAt
    }
  }
}
