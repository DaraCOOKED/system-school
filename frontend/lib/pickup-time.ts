const PHNOM_PENH_OFFSET_MS = 7 * 60 * 60 * 1000;

// A datetime-local value has no timezone. The approval API interprets it in Phnom Penh.
export function pickupInstant(value: string): number | null {
  const match = /^(\d{4})-(\d{2})-(\d{2})T(\d{2}):(\d{2})$/.exec(value);
  if (!match) return null;
  const [, year, month, day, hour, minute] = match.map(Number);
  const localAsUtc = Date.UTC(year, month - 1, day, hour, minute);
  const normalized = new Date(localAsUtc);
  if (normalized.getUTCFullYear() !== year || normalized.getUTCMonth() + 1 !== month
      || normalized.getUTCDate() !== day || normalized.getUTCHours() !== hour
      || normalized.getUTCMinutes() !== minute) return null;
  return localAsUtc - PHNOM_PENH_OFFSET_MS;
}

export function pickupValidationMessage(value: string, now = Date.now()): string | null {
  if (!value) return "Choose a pickup date and time to approve this request.";
  const instant = pickupInstant(value);
  if (instant === null) return "Enter a valid pickup date and time.";
  if (instant <= now) return "Choose a pickup time in the future (Phnom Penh time).";
  return null;
}
