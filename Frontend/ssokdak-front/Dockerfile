# --- Build stage ---
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build

# --- Runtime stage (serve static with nginx) ---
FROM nginx:1.25-alpine
# SPA 라우팅을 위한 기본 설정
COPY nginx.conf /etc/nginx/conf.d/default.conf
# 빌드 산출물 복사
COPY --from=build /app/dist/ /usr/share/nginx/html/
EXPOSE 80