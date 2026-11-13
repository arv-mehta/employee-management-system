import { describe, expect, it } from '@jest/globals';
import { getApiBaseUrl } from './api';

describe('getApiBaseUrl', () => {
  it('accepts local emulator and HTTPS deployment URLs', () => {
    expect(getApiBaseUrl('http://10.0.2.2:8080/api/')).toBe(
      'http://10.0.2.2:8080/api',
    );
    expect(getApiBaseUrl('https://staging.example.test/api')).toBe(
      'https://staging.example.test/api',
    );
  });

  it('rejects missing and malformed URLs', () => {
    expect(() => getApiBaseUrl('')).toThrow('Set EXPO_PUBLIC_API_URL');
    expect(() => getApiBaseUrl('not a URL')).toThrow(
      'must be an absolute HTTP(S) URL',
    );
    expect(() => getApiBaseUrl('file:///tmp/api')).toThrow(
      'must be an absolute HTTP(S) URL',
    );
    expect(() => getApiBaseUrl('https://user:pass@example.test/api')).toThrow(
      'must not include credentials',
    );
  });
});
