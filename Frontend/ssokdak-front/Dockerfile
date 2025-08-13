# ---------- Build stage ----------
FROM node:20-alpine AS build
WORKDIR /app

# deps
COPY package*.json ./
RUN npm ci

# ✅ Jenkins에서 넘기는 VITE 환경변수 하나만 사용
ARG VITE_API_BASE_URL
ENV VITE_API_BASE_URL=$VITE_API_BASE_URL

# 앱 전체 복사
COPY . .

# ✅ 빌드할 때 VITE_API_BASE_URL이 import.meta.env로 주입됨
RUN npm run build -- --mode production

# ---------- Runtime (Nginx) ----------
FROM nginx:1.25-alpine

# Nginx 설정 복사
COPY nginx.conf /etc/nginx/conf.d/default.conf

# 정적 리소스 복사
COPY --from=build /app/dist/ /usr/share/nginx/html/

EXPOSE 80
