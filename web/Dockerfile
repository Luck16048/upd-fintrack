# Frontend: statyczne pliki serwowane przez nginx.
# config.js powstaje przy starcie kontenera ze zmiennych API_URL i FIREBASE_CONFIG.
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY 40-app-config.sh /docker-entrypoint.d/40-app-config.sh
COPY index.html app.js style.css /usr/share/nginx/html/
RUN chmod +x /docker-entrypoint.d/40-app-config.sh
EXPOSE 80
