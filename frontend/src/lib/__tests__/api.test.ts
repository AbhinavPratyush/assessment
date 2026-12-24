import { describe, it, expect } from 'vitest';
import { apiUrl, resolveApiBase } from '../api';

describe('apiUrl', () => {
  it('builds relative /api/v1 path when VITE_API_BASE_URL is unset locally', () => {
    expect(apiUrl('/students')).toBe('/api/v1/students');
    expect(apiUrl('schools')).toBe('/api/v1/schools');
  });

  it('uses configured VITE_API_BASE_URL or falls back cleanly on Render Static Site host', () => {
    expect(resolveApiBase('https://custom.example.com/', 'localhost')).toBe('https://custom.example.com');
    expect(resolveApiBase('', 'frontend-assessment-site.onrender.com')).toBe(
      'https://backend-assessment-wa52.onrender.com'
    );
    expect(resolveApiBase('', 'localhost')).toBe('');
  });
});
