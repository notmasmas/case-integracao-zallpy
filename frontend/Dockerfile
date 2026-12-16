
# imagem Docker do React integrado ao Nginx.
FROM node:24-bookworm-slim AS build

WORKDIR /app

COPY package.json package-lock.json ./
# apropriado para instalar dependências no ci
RUN npm ci 

COPY . .

ARG VITE_API_URL=/api

ENV VITE_API_URL=${VITE_API_URL}

RUN npm run build

# Execução com Nginx
FROM nginx:stable-alpine AS runtime

COPY --from=build /app/dist /usr/share/nginx/html

COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
