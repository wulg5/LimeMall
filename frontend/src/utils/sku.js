export function hasFlashPrice(sku, now) {
  return sku.flashPrice != null && (sku.flashEndEpochMs == null || sku.flashEndEpochMs > now)
}

export function skuPrice(sku, now = Date.now()) {
  return Number(hasFlashPrice(sku, now) ? sku.flashPrice : sku.price)
}

export function cheapestAvailableSku(skus, now = Date.now()) {
  return skus
    .filter(sku => sku.stock > 0)
    .sort((a, b) => skuPrice(a, now) - skuPrice(b, now)
      || Number(hasFlashPrice(b, now)) - Number(hasFlashPrice(a, now)) || a.id - b.id)[0]
}
