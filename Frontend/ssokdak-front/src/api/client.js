import axios from "axios";

const api = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || "http://i13a103.p.ssafy.io:8080",
    withCredentials: false,    // 쿠키, 세션 필요하면 true
    timeout: 10000,
})

// 이메일 중복 체크
export const checkEmailDuplicate = async (email) => {
    const response = await api.post('/api/users/email-check', { email });
    return response.data;
};

// 닉네임 중복 체크  
export const checkNicknameDuplicate = async (nickname) => {
    const response = await api.post('/api/users/nickname-check', { nickname });
    return response.data;
};

// 이메일 인증번호 전송
export const sendEmailVerification = async (email) => {
    const response = await api.post('/api/users/send-email-verification', { email });
    return response.data;
};

// 이메일 인증번호 확인
export const verifyEmail = async (email, code) => {
    const response = await api.post('/api/users/verify-email', { email, code });
    return response.data;
};

// 회원가입
export const signup = async (signupData) => {
    const response = await api.post('/api/users/signup', signupData);
    return response.data;
};

export default api;