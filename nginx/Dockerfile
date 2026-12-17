FROM nginxinc/nginx-unprivileged:1.28-alpine
COPY nginx/default.conf /etc/nginx/conf.d/default.conf
COPY nginx/policies/round_robin.conf /etc/nginx/upstream-policy.conf
COPY frontend /usr/share/nginx/html
