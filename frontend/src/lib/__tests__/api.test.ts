import { describe, it, expect } from 'vitest';
import { apiUrl } from '../api';

describe('apiUrl', () => {
  it('builds relative /api/v1 path when VITE_API_BASE_URL is unset', () => {
    expect(apiUrl('/students')).toBe('/api/v1/students');
    expect(apiUrl('schools')).toBe('/api/v1/schools');
  });
});
