import axios from "axios";

const api = axios.create({
    baseURL: import.meta.env.VITE_API_BASE_URL || "http://i13a103.p.ssafy.io:8080",
    withCredentials: false,    // 쿠키, 세션 필요하면 true
    timeout: 10000,
})

export default api;