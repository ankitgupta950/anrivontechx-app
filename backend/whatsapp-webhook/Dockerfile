# Hardened production Dockerfile for Google Cloud Run
FROM node:20-alpine

ENV NODE_ENV=production
ENV PORT=8080

WORKDIR /usr/src/app

COPY package.json ./
COPY index.js ./

RUN chown -R node:node /usr/src/app
USER node

EXPOSE 8080

CMD ["node", "index.js"]
