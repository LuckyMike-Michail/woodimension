import { createHash, randomInt } from "node:crypto";

/**
 * Registration codes: WD-XX-XXXX, where XX is the product type and XXXX is random.
 * The product-type letters are the same ones the customer app knows (ProductCategory.fromCodePrefix).
 * Only the SHA-256 of a code is stored, so a leaked database does not reveal usable codes. The private
 * code reaches the server only when the owner registers it or gives the piece away (gifts.ts), and is never stored.
 */
export const CODE_PREFIXES: Record<string, string> = {
  keychain: "KC", bookmark: "BK", gaming_decor: "GD", phone_stand: "PS", mini_sign: "MS", wall_art: "WA",
  name_stand: "NS", coaster: "CO", photo_frame: "PF", model_kit: "MK", desk_organiser: "DO", christmas_ornament: "XO",
};

// No 0/O/1/I so a code read off a certificate can't be misread.
const ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
const CODE_PATTERN = /^WD-[A-Z]{2}-[A-Z0-9]{4}$/;

export const MAX_CODES_PER_BATCH = 200;
export const MAX_REDEEM_ATTEMPTS_PER_HOUR = 10;

export function generateCode(categoryId: string): string {
  const prefix = CODE_PREFIXES[categoryId];
  if (!prefix) throw new Error(`Unknown product type: ${categoryId}`);
  const tail = Array.from({ length: 4 }, () => ALPHABET[randomInt(ALPHABET.length)]).join("");
  return `WD-${prefix}-${tail}`;
}

/** Uppercases and re-inserts dashes, so "wdbk1234" and "WD BK 1234" both become "WD-BK-1234". */
export function normaliseCode(raw: string): string {
  const compact = raw.toUpperCase().replace(/[^A-Z0-9]/g, "");
  return compact.length === 8 && compact.startsWith("WD") ? `WD-${compact.slice(2, 4)}-${compact.slice(4)}` : raw.trim().toUpperCase();
}

export const isWellFormedCode = (code: string): boolean => CODE_PATTERN.test(code);

export const hashCode = (code: string): string => createHash("sha256").update(code).digest("hex");

export function categoryOfCode(code: string): string | undefined {
  const prefix = code.slice(3, 5);
  return Object.keys(CODE_PREFIXES).find((id) => CODE_PREFIXES[id] === prefix);
}
