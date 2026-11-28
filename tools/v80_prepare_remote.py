"""Prepare native ARM64 candidate and disposable PG17.6/prod-profile smoke; no deploy."""
import os
import subprocess

script = r'''
set -eu
cd /tmp/novexa-v80-release-3c98af9
test "$(sha256sum app.jar | cut -d' ' -f1)" = 01d2c664ea6b2db5b5cd3e0452ab7dc2080bdbba07b4ae4a581908edbd43e089
cat > Dockerfile <<'EOF'
FROM novexa-api:v79-rc.2-arm64-22fb557-debeef16
COPY --chown=10001:10001 app.jar /app/app.jar
LABEL org.opencontainers.image.revision="3c98af9" com.novexa.flyway.migrations="V1-V63-except-V54,V71-V80" org.opencontainers.image.version="v80-candidate"
EOF
test "$(sudo -n docker image inspect novexa-api:v79-rc.2-arm64-22fb557-debeef16 --format '{{.Id}}')" = sha256:4d0267c33062ff0925224480c0eb22b3616e4f7143c0193592d2e3eb89c32a5f
sudo -n docker build --network none -t novexa-api:v80-candidate-3c98af9 .
sudo -n docker image inspect novexa-api:v80-candidate-3c98af9 --format 'IMAGE={{.Id}} ARCH={{.Architecture}} REPO_DIGESTS={{json .RepoDigests}}'
sudo -n docker network create --internal novexa-v80-qualification-3c98af9 >/dev/null
cleanup() {
 sudo -n docker rm -f novexa-v80-qualification-api novexa-v80-qualification-pg >/dev/null 2>&1 || true
 sudo -n docker network rm novexa-v80-qualification-3c98af9 >/dev/null 2>&1 || true
 rm -f candidate.env
}
trap cleanup EXIT
umask 077
password=$(cat /proc/sys/kernel/random/uuid)
cat > candidate.env <<EOF
SPRING_PROFILES_ACTIVE=prod
DB_URL=jdbc:postgresql://novexa-v80-qualification-pg:5432/novexa_v80_qualification
DB_USERNAME=synthetic
DB_PASSWORD=$password
JWT_SECRET=synthetic-isolated-only-not-a-production-secret-3c98af9
CORS_ALLOWED_ORIGINS=https://qualification.invalid
OCI_REGION=sa-saopaulo-1
OCI_NAMESPACE=gr5dyfbsky1p
OCI_BUCKET=novexa-produto-imagens
API_PUBLIC_URL=https://163-176-231-214.sslip.io
IMAGE_URL_TTL_SECONDS=900
JAVA_TOOL_OPTIONS=-Xms128m -Xmx512m -Duser.timezone=America/Sao_Paulo
NOVEXA_SCHEDULERS_LIQUIDACAO_CARTAO_ENABLED=false
EOF
sudo -n docker run -d --name novexa-v80-qualification-pg --network novexa-v80-qualification-3c98af9 --cpus 0.5 --memory 384m --tmpfs /var/lib/postgresql/data -e POSTGRES_DB=novexa_v80_qualification -e POSTGRES_USER=synthetic -e POSTGRES_PASSWORD="$password" postgres:17.6 >/dev/null
for i in $(seq 1 40); do
 if sudo -n docker exec novexa-v80-qualification-pg pg_isready -U synthetic -d novexa_v80_qualification >/dev/null; then break; fi
 sleep 2
done
run_api() {
 sudo -n docker run -d --name novexa-v80-qualification-api --network novexa-v80-qualification-3c98af9 --cpus 1 --memory 768m -p 127.0.0.1:18880:8080 --env-file candidate.env -e SPRING_FLYWAY_TARGET="$1" novexa-api:v80-candidate-3c98af9 >/dev/null
}
run_api 79
sleep 35
sudo -n docker logs novexa-v80-qualification-api > baseline79.log 2>&1
sudo -n docker exec novexa-v80-qualification-pg psql -U synthetic -d novexa_v80_qualification -Atc "select version(); select max(version::int) from flyway_schema_history where success;"
sudo -n docker rm -f novexa-v80-qualification-api >/dev/null
sql="select md5(string_agg(table_name||column_name||data_type||is_nullable,',' order by table_name,column_name)) from information_schema.columns where table_schema='public' and table_name not in ('produto_imagem_limpeza_pendente','flyway_schema_history');"
before=$(sudo -n docker exec novexa-v80-qualification-pg psql -U synthetic -d novexa_v80_qualification -Atc "$sql")
run_api 80
passed=false
for i in $(seq 1 45); do
 if sudo -n docker exec novexa-v80-qualification-api curl -fsS http://127.0.0.1:8080/actuator/health/readiness > readiness.json 2>/dev/null; then passed=true; break; fi
 sleep 2
done
sudo -n docker logs novexa-v80-qualification-api > candidate80.log 2>&1
if test "$passed" != true; then tail -50 candidate80.log; exit 1; fi
after=$(sudo -n docker exec novexa-v80-qualification-pg psql -U synthetic -d novexa_v80_qualification -Atc "$sql")
test "$before" = "$after"
echo "EXISTING_SCHEMA_FINGERPRINT=$after PRESERVED"
sudo -n docker exec novexa-v80-qualification-pg psql -U synthetic -d novexa_v80_qualification -Atc "select version,success from flyway_schema_history where version in ('79','80'); select count(*) from produto_imagem_limpeza_pendente;"
cat readiness.json
sudo -n docker exec novexa-v80-qualification-api curl -fsS http://127.0.0.1:8080/actuator/health/liveness
echo 'PG17.6 V79->V80 HIBERNATE_VALIDATE PROD_PROFILE READINESS LIVENESS: PASS'
sudo -n docker inspect novexa-api --format 'PRODUCTION_IMAGE={{.Image}} HEALTH={{.State.Health.Status}} RESTARTS={{.RestartCount}}'
'''
ssh = ["ssh", "-i", os.path.join(os.environ["USERPROFILE"], "Downloads", "ssh-key-2026-10-09 (3).key"),
       "-o", "IdentitiesOnly=yes", "-o", "BatchMode=yes", "ubuntu@163.176.231.214", "bash -s"]
raise SystemExit(subprocess.run(ssh, input=script.encode()).returncode)
