import axios from 'axios';

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || "https://www.ssokdak.site", // 배포된 백엔드 서버
  // NOTE: Content-Type은 요청별로 결정되도록 두며, 전역에서 강제하지 않는다
  timeout: 30000, // 30초 타임아웃 추가
  withCredentials: false, // CORS 요청 시 credentials 비활성화
});

// 요청 인터셉터 - JWT 토큰 자동 추가 및 Content-Type 조건 처리
api.interceptors.request.use(
  (config) => {
    console.log('API 요청:', config.method?.toUpperCase(), config.url);
    
    // 로그인 요청 시 데이터 로그 완전 생략
    if (!config.url?.includes('/login')) {
      console.log('요청 데이터:', config.data);
    }

    const token = localStorage.getItem('accessToken');
    if (token) {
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
      console.log('Content-Type: multipart/form-data (by FormData)');
    } else {
      // JSON 요청의 경우에만 기본 Content-Type 지정 (이미 지정되어 있으면 유지)
      // eslint-disable-next-line dot-notation
      if (!config.headers['Content-Type'] && !config.headers['content-type']) {
        // eslint-disable-next-line dot-notation
        config.headers['Content-Type'] = 'application/json';
      }
      console.log('Content-Type:', config.headers['Content-Type'] || config.headers['content-type']);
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
    console.log('API 응답 성공:', response.status, response.config.url);
    
    // 로그인 응답 시 토큰 마스킹
    if (response.config.url?.includes('/login') && response.data) {
      console.log('응답 데이터: [로그인 성공 - 토큰 정보 숨김]');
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
      // 토큰이 만료되었거나 유효하지 않은 경우
      localStorage.removeItem('accessToken');
      localStorage.removeItem('refreshToken');
      // 로그인 페이지로 리다이렉트
      window.location.href = '/login';
    }
    return Promise.reject(error);
  }
);

export default api;
