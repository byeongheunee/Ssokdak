# ---------- Build stage ----------
FROM node:20-alpine AS build
WORKDIR /app

# deps
COPY package*.json ./
RUN npm ci

# ✅ Jenkins에서 넘기는 VITE_* 빌드 인자 선언
ARG VITE_API_BASE
ARG VITE_AUDIO_BASE
ARG VITE_WS_BASE

# ✅ Vite가 읽도록 환경변수로 노출 (import.meta.env.*)
ENV VITE_API_BASE=${VITE_API_BASE}
ENV VITE_AUDIO_BASE=${VITE_AUDIO_BASE}
ENV VITE_WS_BASE=${VITE_WS_BASE}

# 앱 소스 복사
COPY . .

# ✅ 항상 prod 모드로 빌드 (주입된 ENV가 번들에 박힘)
#    중요: npm 인자 경계로 -- 를 넣어야 함
RUN npm run build -- --mode production

# ---------- Runtime (Nginx) ----------
FROM nginx:1.25-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/ /usr/share/nginx/html/
EXPOSE 80
