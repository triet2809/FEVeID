# ---- Giai đoạn 1: build React ra file tĩnh (Node, KHÔNG mang lên server) ----
FROM node:24-alpine AS build
WORKDIR /app

# Chỉ copy 2 file khai báo thư viện trước: lớp npm ci chỉ chạy lại khi thư viện đổi
COPY package.json package-lock.json ./
RUN npm ci

# Sửa code chỉ làm đổi từ lớp này trở xuống
COPY . .
RUN npm run build

# ---- Giai đoạn 2: Caddy phục vụ file tĩnh + chuyển /api sang backend ----
FROM caddy:2-alpine
COPY Caddyfile /etc/caddy/Caddyfile
COPY --from=build /app/dist /srv