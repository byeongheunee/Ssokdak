# ---------- Build stage ----------
FROM node:20-alpine AS build
WORKDIR /app

# 패키지 설치
COPY package*.json ./
RUN npm ci

# 빌드 인자 → Vite 환경변수로 전달
ARG VITE_API_BASE_URL
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL

# 소스 복사 후 빌드
COPY . .
RUN npm run build -- --mode production

# ---------- Runtime (Nginx) ----------
FROM nginx:1.25-alpine

# 최신 캐시 안 보이게 설정
RUN rm /etc/nginx/conf.d/default.conf
COPY nginx.conf /etc/nginx/conf.d/default.conf

# 정적 리소스 배포
COPY --from=build /app/dist/ /usr/share/nginx/html/
EXPOSE 80
