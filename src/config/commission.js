export const COMMISSION_RATE = 0.08
export const COMMISSION_PERCENT = 8

export function calculateCommissionAmounts(baseAmount, rate = COMMISSION_RATE) {
  const base = Math.round((Number(baseAmount) || 0) * 100) / 100
  const commission = Math.round(base * rate * 100) / 100

  return {
    commission,
    vendorAmount: Math.round((base - commission) * 100) / 100,
  }
}
