import { describe, expect, it, beforeEach } from 'vitest';
import en from '../locales/en.json';
import hi from '../locales/hi.json';
import { getInitialLanguage, LANG_STORAGE_KEY, persistLanguage } from '../index';

function flattenKeys(obj: Record<string, unknown>, prefix = ''): string[] {
  return Object.entries(obj).flatMap(([k, v]) => {
    const key = prefix ? `${prefix}.${k}` : k;
    if (v && typeof v === 'object' && !Array.isArray(v)) {
      return flattenKeys(v as Record<string, unknown>, key);
    }
    return [key];
  });
}

describe('i18n translation bundles & persistence', () => {
  beforeEach(() => {
    window.localStorage.clear();
  });

  it('maintains 1:1 key parity between en.json and hi.json', () => {
    const enKeys = flattenKeys(en).sort();
    const hiKeys = flattenKeys(hi).sort();
    expect(hiKeys).toEqual(enKeys);
  });

  it('persists and restores language choice in localStorage', () => {
    expect(getInitialLanguage()).toBe('en');
    persistLanguage('hi');
    expect(window.localStorage.getItem(LANG_STORAGE_KEY)).toBe('hi');
    expect(getInitialLanguage()).toBe('hi');
    expect(document.documentElement.lang).toBe('hi');
  });
});

