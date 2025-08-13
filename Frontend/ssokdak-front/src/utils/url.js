export function toAbsoluteUrl(pathOrUrl, origin = import.meta.env.VITE_API_ORIGIN) {
    if (!pathOrUrl) return '';
  
    const s = String(pathOrUrl);
  
    // 이미 절대 URL 이거나 data:/blob: 은 그대로 반환
    if (/^(?:https?:|data:|blob:)/i.test(s)) return s;
  
    // protocol-relative //domain 경로도 허용
    if (/^\/\//.test(s)) return `https:${s}`;
  
    const base = String(origin || '').trim();
  
    // ❗ origin이 없으면 강제로 에러(로컬 오리진으로 잘못 붙는 걸 차단)
    if (!base) {
      throw new Error('[toAbsoluteUrl] Missing origin for relative path. Set VITE_API_ORIGIN.');
    }
  
    const normalizedBase = base.replace(/\/+$/, '');
    const normalizedPath = s.replace(/^\/+/, '');
    return `${normalizedBase}/${normalizedPath}`;
  }