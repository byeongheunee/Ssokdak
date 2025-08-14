import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "https://www.ssokdak.site", // 배포된 백엔드 서버
  // NOTE: Content-Type은 요청별로 결정되도록 두며, 전역에서 강제하지 않는다
  timeout: 10000, // 10초 타임아웃으로 단축
  withCredentials: false, // CORS 요청 시 credentials 비활성화
});

// 인증 제외(공개) 엔드포인트 목록
const PUBLIC_ENDPOINTS = [
  '/api/users/login',
  '/api/users/signup',
  '/api/users/email-send',
  '/api/users/email-verify',
  '/api/users/email-check',
  '/api/users/nickname-check',
  '/api/users/password-reset',
  '/api/users/password-reset/send',
  '/api/users/refresh',
  '/api/users/logout',
  '/api/device/verify',
];

function shouldAttachAuth(url) {
  if (!url) return true;
  return !PUBLIC_ENDPOINTS.some((path) => url.includes(path));
}

// 요청 인터셉터 - JWT 토큰 자동 추가 및 Content-Type 조건 처리
api.interceptors.request.use(
  (config) => {
    // 개발 환경에서만 로깅
    if (import.meta.env.DEV) {
      console.log('API 요청:', config.method?.toUpperCase(), config.url);
    }

    const token = localStorage.getItem('accessToken');
    if (token && shouldAttachAuth(config.url)) {
      // eslint-disable-next-line dot-notation
      config.headers['Authorization'] = `Bearer ${token}`;
    }

    // FormData인 경우 브라우저가 multipart/form-data; boundary를 자동으로 세팅하도록 강제 헤더 제거
    if (config.data instanceof FormData) {
      // eslint-disable-next-line dot-notation
      delete config.headers['Content-Type'];
      // axios 일부 버전에서 소문자 키로도 존재할 수 있음
      // eslint-disable-next-line dot-notation
      delete config.headers['content-type'];
    } else {
      // JSON 요청의 경우에만 기본 Content-Type 지정 (이미 지정되어 있으면 유지)
      // eslint-disable-next-line dot-notation
      if (!config.headers['Content-Type'] && !config.headers['content-type']) {
        // eslint-disable-next-line dot-notation
        config.headers['Content-Type'] = 'application/json';
      }
    }

    return config;
  },
  (error) => {
    console.error('요청 인터셉터 에러:', error);
    return Promise.reject(error);
  }
);

// 응답 인터셉터 - 토큰 만료 처리
api.interceptors.response.use(
  (response) => {
    // 개발 환경에서만 로깅
    if (import.meta.env.DEV) {
      console.log('API 응답 성공:', response.status, response.config.url);
    }
    
    return response;
  },
  async (error) => {
    console.error('API 응답 에러:', {
      status: error.response?.status,
      statusText: error.response?.statusText,
      url: error.config?.url,
      message: error.message,
      code: error.code
    });

    if (error.response?.status === 401) {
      // 로그아웃 API는 401 에러 처리에서 제외 (이미 만료된 토큰일 수 있음)
      if (error.config?.url?.includes('/logout')) {
        return Promise.reject(error);
      }

      // 프로필 이미지 개별 리소스 401은 글로벌 로그아웃으로 처리하지 않음
      if (error.config?.url?.includes('/profile-image')) {
        return Promise.reject(error);
      }

      // 토큰이 만료되었거나 유효하지 않은 경우
      localStorage.removeItem('accessToken');
      localStorage.removeItem('refreshToken');

      // 전체 리로드 대신 앱에 이벤트 통지하여 SPA 내부에서 처리
      try {
        window.dispatchEvent(new CustomEvent('app:unauthorized'));
      } catch (e) {}
    }
    return Promise.reject(error);
  }
);

export default api;
