const ticks = [
  { from: 500_000n, tick: 1_000n },
  { from: 200_000n, tick: 500n },
  { from: 50_000n, tick: 100n },
  { from: 20_000n, tick: 50n },
  { from: 5_000n, tick: 10n },
  { from: 2_000n, tick: 5n },
];

export function positiveInteger(value: string): bigint | null {
  if (!/^\d+$/.test(value)) return null;
  const number = BigInt(value);
  return number > 0n ? number : null;
}

export function stepPrice(price: bigint, direction: 1 | -1): bigint {
  const edge = direction === 1 ? price : price - 1n;
  const tick = ticks.find(range => edge >= range.from)?.tick ?? 1n;
  const next = (edge / tick + (direction === 1 ? 1n : 0n)) * tick;
  return next > 0n ? next : 1n;
}

export function estimateBuyOrder(price: bigint, quantity: bigint) {
  const amount = price * quantity;
  const fee = amount * 15n / 100_000n;
  return { amount, fee, requiredCash: amount + fee };
}

export function maxBuyQuantity(price: bigint, availableCash: bigint): bigint {
  if (price <= 0n || availableCash <= 0n) return 0n;
  let lower = 0n;
  let upper = availableCash / price;
  while (lower < upper) {
    const quantity = (lower + upper + 1n) / 2n;
    if (estimateBuyOrder(price, quantity).requiredCash <= availableCash) {
      lower = quantity;
    } else {
      upper = quantity - 1n;
    }
  }
  return lower;
}
