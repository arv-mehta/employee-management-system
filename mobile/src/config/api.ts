export function getApiBaseUrl(value = process.env.EXPO_PUBLIC_API_URL): string {
  const apiBaseUrl = value?.trim();
  if (!apiBaseUrl) {
    throw new Error('Set EXPO_PUBLIC_API_URL for the selected environment.');
  }

  let url: URL;
  try {
    url = new URL(apiBaseUrl);
  } catch {
    throw new Error('EXPO_PUBLIC_API_URL must be an absolute HTTP(S) URL.');
  }

  if (url.protocol !== 'http:' && url.protocol !== 'https:') {
    throw new Error('EXPO_PUBLIC_API_URL must be an absolute HTTP(S) URL.');
  }

  if (url.username || url.password || url.search || url.hash) {
    throw new Error(
      'EXPO_PUBLIC_API_URL must not include credentials, query parameters, or fragments.',
    );
  }

  return apiBaseUrl.replace(/\/+$/, '');
}
