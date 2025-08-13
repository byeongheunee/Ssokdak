# ---------- Build stage ----------
FROM node:20-alpine AS build
WORKDIR /app

# 패키지 설치
COPY package*.json ./
RUN npm ci

# ✅ Jenkins에서 넘기는 VITE_* 빌드 인자 선언
ARG VITE_API_BASE
ARG VITE_AUDIO_BASE
ARG VITE_WS_BASE

# ✅ Vite가 인식할 수 있도록 환경변수로 주입
ENV VITE_API_BASE=$VITE_API_BASE
ENV VITE_AUDIO_BASE=$VITE_AUDIO_BASE
ENV VITE_WS_BASE=$VITE_WS_BASE

# 전체 앱 복사
COPY . .

# ✅ 항상 production 모드로 빌드
RUN npm run build -- --mode production

# ---------- Runtime (Nginx) ----------
FROM nginx:1.25-alpine

# Nginx 설정 복사
COPY nginx.conf /etc/nginx/conf.d/default.conf

# 정적 파일 복사
COPY --from=build /app/dist/ /usr/share/nginx/html/

EXPOSE 80
