import api from './index';

// ---- Helpers ---------------------------------------------------------------
function assertValidId(id, label = 'id') {
  if (id === undefined || id === null || id === 'null' || id === '' || Number.isNaN(Number(id))) {
    const msg = `[api] Invalid ${label}: ${id}`;
    console.warn(msg);
    throw new Error(msg);
  }
}

function assertValidDate(date, label = 'date') {
  if (date === undefined || date === null || date === 'null' || date === '') {
    const msg = `[api] Invalid ${label}: ${date}`;
    console.warn(msg);
    throw new Error(msg);
  }
  // 허용 포맷: YYYY-MM-DD
  const isValid = typeof date === 'string' && /^\d{4}-\d{2}-\d{2}$/.test(date);
  if (!isValid) {
    const msg = `[api] Invalid ${label}: ${date}`;
    console.warn(msg);
    throw new Error(msg);
  }
}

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
  const refreshToken = localStorage.getItem('refreshToken');
  return api.post('/api/users/logout', { refreshToken });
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
  return api.post('/api/users/password-reset/send', { email });
}

// 비밀번호 재설정
export function resetPassword(email, newPassword) {
  return api.post('/api/users/password-reset', { email, newPassword });
}

// 사용자 정보 조회
export function getUserInfo() {
  return api.get('/api/users/me');
}

// 사용자 정보 수정
export function updateUserInfo(userData) {
  return api.put('/api/users/me', userData);
}

// 사용자 탈퇴
export function deleteUser() {
  const token = localStorage.getItem('accessToken')
  return api.delete('/api/users/me', {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 비밀번호 변경
export function changePassword(passwordData) {
  return api.put('/api/users/me/password', passwordData);
}

// 이메일 중복 체크
export function checkEmail(email) {
  return api.post('/api/users/email-check', { email });
}

// 닉네임 중복 체크
export function checkNickname(nickname) {
  return api.post('/api/users/nickname-check', { nickname });
}

// ===== 자녀 관련 API =====

// 자녀 등록
export function createChild(data) {
  // Authorization, Content-Type 등은 전역 axios 인스턴스(api) 인터셉터에서 처리
  return api.post('/api/children', data)
}

// 자녀 목록 조회
export function getChildren() {
  const token = localStorage.getItem('accessToken')
  return api.get('/api/children', {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 자녀 상세 정보 조회
export function getChildDetail(childId) {
  assertValidId(childId, 'childId')
  const token = localStorage.getItem('accessToken')
  return api.get(`/api/children/${childId}`, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 자녀 정보 수정
export function updateChild(childId, data) {
  assertValidId(childId, 'childId')
  return api.put(`/api/children/${childId}`, data)
}

// 자녀 삭제
export function deleteChild(childId) {
  const token = localStorage.getItem('accessToken')
  return api.delete(`/api/children/${childId}`, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 자녀 성향 추가
export function addChildDescription(childId, content) {
  assertValidId(childId, 'childId')
  const token = localStorage.getItem('accessToken')
  return api.post(`/api/children/${childId}/descriptions`, { content }, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 자녀 성향 목록 조회
export function getChildDescriptions(childId) {
  assertValidId(childId, 'childId')
  const token = localStorage.getItem('accessToken')
  return api.get(`/api/children/${childId}/descriptions`, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 자녀 성향 수정
export function updateChildDescription(descriptionId, content) {
  const token = localStorage.getItem('accessToken')
  return api.put(`/api/children/descriptions/${descriptionId}`, { content }, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 감지어 등록
export function addDetectWord(childId, word) {
  assertValidId(childId, 'childId')
  const token = localStorage.getItem('accessToken')
  return api.post(`/api/children/${childId}/detect-words`, { word }, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 감지어 목록 조회
export function getDetectWords(childId) {
  assertValidId(childId, 'childId')
  const token = localStorage.getItem('accessToken')
  return api.get(`/api/children/${childId}/detect-words`, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 감지어 삭제
export function deleteDetectWord(detectWordId) {
  assertValidId(detectWordId, 'detectWordId')
  const token = localStorage.getItem('accessToken')
  return api.delete(`/api/children/detect-words/${detectWordId}`, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 자녀 프로필 이미지 조회
export function getChildProfileImage(childId) {
  assertValidId(childId, 'childId')
  const token = localStorage.getItem('accessToken')
  return api.get(`/api/children/${childId}/profile-image`, { 
    responseType: 'blob',
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 기기 정보 조회
export function getDeviceInfo(serialNumber) {
  const token = localStorage.getItem('accessToken')
  return api.get(`/api/device/descriptions?serial=${serialNumber}`, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  });
}

// 기기 목소리 타입 변경
export function changeDeviceVoice(serialNumber, voiceType) {
  const token = localStorage.getItem('accessToken');
  return api.patch(`/api/device/${serialNumber}/voice-type`, { voiceType }, {
    headers: {
      'Authorization': `Bearer ${token}`
    }
  })
}

// 자녀 리포트 API
// 특정 날의 리포트 조회
export function getChildReport(childId, date) {
  assertValidId(childId, 'childId');
  assertValidDate(date, 'date');
  return api.get(`/api/children/${childId}/date/${date}`)
}

// 가장 최근 리포트 조회
export function getLatestChildReport(childId) {
  assertValidId(childId, 'childId');
  return api.get(`/api/children/${childId}/date-latest`);
}

// 리포트 존재 날짜 목록
export function getChildReportDates(childId) {
  assertValidId(childId, 'childId');
  return api.get(`/api/children/${childId}/conversations`);
}

// 시리얼 넘버 조회
export function verifySerial(serialNumber) {
  return api.get(`/api/device/verify?serial=${serialNumber}`);
}