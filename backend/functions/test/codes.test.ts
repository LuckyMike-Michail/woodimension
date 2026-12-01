import { describe, expect, it } from "vitest";
import { categoryOfCode, CODE_PREFIXES, generateCode, hashCode, isWellFormedCode, normaliseCode } from "../src/codes.js";

describe("registration codes", () => {
  it("generates well-formed codes for every product type, with that type's letters", () => {
    for (const id of Object.keys(CODE_PREFIXES)) {
      const code = generateCode(id);
      expect(isWellFormedCode(code)).toBe(true);
      expect(categoryOfCode(code)).toBe(id);
    }
  });
  it("never uses look-alike characters in the random part", () => {
    for (let i = 0; i < 300; i++) expect(generateCode("bookmark").slice(6)).not.toMatch(/[01OI]/);
  });
  it("refuses an unknown product type", () => { expect(() => generateCode("sofa")).toThrow(); });
  it("normalises typed codes the way the app does", () => {
    expect(normaliseCode("wdbk1234")).toBe("WD-BK-1234");
    expect(normaliseCode(" wd bk 1234 ")).toBe("WD-BK-1234");
    expect(normaliseCode("nonsense")).toBe("NONSENSE");
  });
  it("hashes deterministically and never stores the code itself", () => {
    expect(hashCode("WD-BK-ABCD")).toBe(hashCode("WD-BK-ABCD"));
    expect(hashCode("WD-BK-ABCD")).not.toContain("ABCD");
    expect(hashCode("WD-BK-ABCD")).toHaveLength(64);
  });
});
