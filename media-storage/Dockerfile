FROM node:24-alpine
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci --omit=dev --no-audit --no-fund && npm cache clean --force
COPY server.mjs migrate.mjs ./
RUN mkdir -p /app/storage && chown -R node:node /app
ENV PORT=8090 STORAGE_ROOT=/app/storage
EXPOSE 8090
USER node
HEALTHCHECK --interval=10s --timeout=4s --retries=5 CMD wget -qO- http://127.0.0.1:8090/health >/dev/null
CMD ["node", "server.mjs"]
