import api from './index';

// 회원가입 API
export function signup(userData) {
  return api.post('/api/users/signup', userData);
}

// 로그인 API
export function login(loginData) {
  return api.post('/api/users/login', loginData);
}

// 로그아웃 API
export function logout() {
  return api.post('/api/users/logout');
}

// 토큰 갱신 API
export function refreshToken() {
  const refreshToken = localStorage.getItem('refreshToken');
  return api.post('/api/users/refresh', { refreshToken });
}

// 이메일 인증 API
export function sendEmailVerification(email) {
  return api.post('/api/users/email-send', { email });
}

// 이메일 인증 확인 API
export function verifyEmail(email, code) {
  return api.post('/api/users/email-verify', { email, code });
}

// 비밀번호 재설정 이메일 발송
export function sendPasswordResetEmail(email) {
  return api.post('/api/users/password-reset/email', { email });
}

// 비밀번호 재설정
export function resetPassword(token, newPassword) {
  return api.post('/api/users/password-reset', { token, newPassword });
}

// 사용자 정보 조회
export function getUserInfo() {
  return api.get('/api/users/me');
}

// 사용자 정보 수정
export function updateUserInfo(userData) {
  return api.put('/api/users/me', userData);
}

// 비밀번호 변경
export function changePassword(passwordData) {
  return api.put('/api/users/password', passwordData);
}
