import test from "node:test";
import assert from "node:assert/strict";
import { LANGUAGES, translations } from "./i18n-data.js";

test("every supported language contains the Turkish base keys", () => {
  const baseKeys = Object.keys(translations.tr);

  for (const { code } of LANGUAGES) {
    const missingKeys = baseKeys.filter((key) => !(key in translations[code]));
    assert.deepEqual(missingKeys, [], `${code} has missing translation keys`);
  }
});

test("status terminology is localized rather than copied literally", () => {
  assert.equal(translations.tr["status.UP"], "Çalışıyor");
  assert.equal(translations.tr["status.DOWN"], "Erişilemiyor");
  assert.notEqual(translations.fr["status.DEGRADED"], "DEGRADED");
  assert.notEqual(translations.de["status.UNKNOWN"], "UNKNOWN");
});
