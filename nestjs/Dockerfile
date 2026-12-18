FROM node:24-alpine AS build

WORKDIR /app

COPY nestjs/package.json nestjs/package-lock.json ./
RUN npm ci

COPY nestjs/nest-cli.json nestjs/tsconfig.json nestjs/tsconfig.build.json ./
COPY nestjs/src ./src
RUN npm run build

FROM node:24-alpine

ENV NODE_ENV=production \
    PORT=3000

WORKDIR /app
COPY nestjs/package.json nestjs/package-lock.json ./
RUN npm ci --omit=dev \
    && npm cache clean --force

COPY --from=build --chown=node:node /app/dist ./dist

USER node

EXPOSE 3000
CMD ["node", "dist/main.js"]
