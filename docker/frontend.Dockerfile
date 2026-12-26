FROM node:22-alpine AS builder

WORKDIR /opt/frontend

COPY workspace/frontend/package.json workspace/frontend/package-lock.json* /opt/frontend/
RUN if [ -f package-lock.json ]; then npm ci --prefer-offline; else npm install; fi

COPY workspace/frontend/index.html workspace/frontend/vite.config.js /opt/frontend/
COPY workspace/frontend/src /opt/frontend/src
RUN npm run build -- --outDir /opt/dist-baked

COPY docker/frontend-entrypoint.sh /usr/local/bin/frontend-entrypoint.sh
RUN chmod +x /usr/local/bin/frontend-entrypoint.sh

ENTRYPOINT ["/usr/local/bin/frontend-entrypoint.sh"]

FROM nginx:1.27-alpine AS runtime

COPY docker/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=builder /opt/dist-baked /usr/share/nginx/html

EXPOSE 80
