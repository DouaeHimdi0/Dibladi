export function toSafeNumber(value, fallback = 0) {
  const numeric = value == null || value === '' ? Number(fallback) : Number(value)

  if (Number.isFinite(numeric)) {
    return numeric
  }

  return fallback
}

export function productRequiresSelection(product) {
  if (!product) {
    return false
  }

  const variants = Array.isArray(product.variants) ? product.variants : []
  const requiredCharacteristics = Array.isArray(product.requiredCharacteristics)
    ? product.requiredCharacteristics.some((characteristic) =>
        Array.isArray(characteristic?.options) && characteristic.options.length > 0,
      )
    : product.requiredCharacteristics === true
  const hasRequiredVariantSelection = product.hasVariants === true || product.requiresSelection === true || requiredCharacteristics || product.variantSelectionRequired === true

  return hasRequiredVariantSelection || variants.some((variant) => Object.keys(getVariantAttributes(variant)).length > 0)
}

export function getMissingVariantAttributes(product, selection = {}) {
  const variants = Array.isArray(product?.variants) ? product.variants : []
  const optionsByAttribute = new Map()

  variants.forEach((variant) => {
    Object.entries(getVariantAttributes(variant)).forEach(([key, value]) => {
      if (!optionsByAttribute.has(key)) {
        optionsByAttribute.set(key, new Set())
      }
      optionsByAttribute.get(key).add(String(value).trim())
    })
  })

  return [...optionsByAttribute].filter(([key, options]) => {
    const selected = selection?.[key]
    return selected == null || String(selected).trim() === '' || !options.has(String(selected).trim())
  }).map(([key]) => key)
}

export function resolveSelectedVariant(product, selection = {}) {
  const variants = Array.isArray(product?.variants) ? product.variants : []
  const missingAttributes = getMissingVariantAttributes(product, selection)
  if (!variants.length || missingAttributes.length) {
    return null
  }

  const requiredKeys = [...new Set(variants.flatMap((variant) => Object.keys(getVariantAttributes(variant))))]
  return variants.find((variant) => {
    const attributes = getVariantAttributes(variant)
    return requiredKeys.length > 0 && requiredKeys.every((key) =>
      String(selection?.[key] ?? '').trim() === String(attributes[key] ?? '').trim(),
    )
  }) ?? null
}

export function getCartPrice(product, variant = null) {
  const basePrice = toSafeNumber(product?.priceValue ?? product?.price ?? product?.unitPrice ?? 0)
  return toSafeNumber(variant?.priceValue ?? variant?.price, basePrice)
}

export function resolveCartAddition(product, quantity = 1, variant = null) {
  const safeProduct = product ?? {}
  const resolvedVariant = variant
    ? resolveSelectedVariant(safeProduct, getVariantAttributes(variant))
    : null
  const requiresSelection = productRequiresSelection(safeProduct) && !resolvedVariant
  const variantPrice = getCartPrice(safeProduct, resolvedVariant)
  const safeQuantity = Number(quantity)
  const normalizedQuantity = Number.isFinite(safeQuantity) && safeQuantity > 0 ? safeQuantity : 1

  return {
    requiresSelection,
    message: requiresSelection
      ? 'Veuillez choisir les caractéristiques du produit avant de l\'ajouter au panier'
      : '',
    price: variantPrice,
    item: {
      id: safeProduct.id,
      name: safeProduct.name ?? 'Produit DiblaDi',
      image: safeProduct.image ?? safeProduct.imageUrl ?? safeProduct.images?.[0] ?? '',
      price: variantPrice,
      priceValue: variantPrice,
      deliveryFee: toSafeNumber(safeProduct.deliveryFeeValue ?? safeProduct.deliveryFee ?? 40, 40),
      deliveryFeeValue: toSafeNumber(safeProduct.deliveryFeeValue ?? safeProduct.deliveryFee ?? 40, 40),
      vendorId: onSafeNumberId(safeProduct.vendorId ?? safeProduct.sellerId),
      sellerId: onSafeNumberId(safeProduct.vendorId ?? safeProduct.sellerId),
      variantId: resolvedVariant?.id ?? safeProduct.variantId ?? null,
      variantLabel: resolvedVariant?.combinationLabel ?? safeProduct.variantLabel ?? null,
      quantity: normalizedQuantity,
    },
  }
}

export function getVariantAttributes(variant) {
  if (variant?.attributes && typeof variant.attributes === 'object') {
    return cleanVariantAttributes(variant.attributes)
  }

  if (!variant?.combinationLabel) {
    return {}
  }

  try {
    const parsed = JSON.parse(variant.combinationLabel)
    return parsed && typeof parsed === 'object' ? cleanVariantAttributes(parsed) : {}
  } catch {
    return {}
  }
}

function cleanVariantAttributes(attributes) {
  return Object.fromEntries(Object.entries(attributes).filter(([key, value]) => {
    const normalizedKey = key.normalize('NFD').replace(/[\u0300-\u036f]/g, '').toLowerCase()
    return normalizedKey !== 'type' && normalizedKey !== 'quantity' && normalizedKey !== 'quantite' &&
      value != null && String(value).trim() !== ''
  }))
}

function onSafeNumberId(value) {
  const numeric = Number(value)
  return Number.isFinite(numeric) ? numeric : null
}
