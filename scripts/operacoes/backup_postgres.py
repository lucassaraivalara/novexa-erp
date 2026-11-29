#!/usr/bin/python3
"""Backup lógico privado; executar como root na VM Oracle, fora do ERP."""
import datetime
import argparse
import fcntl
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import sys
import uuid
from urllib.parse import urlsplit

DIRECTORY = Path("/var/backups/novexa-postgres")
ENV_FILE = Path("/etc/novexa/novexa-api.env")
CA_FILE = Path("/etc/novexa/backup-ca.crt")
IMAGE = "postgres:17-alpine@sha256:eee6c6e1b0894fa4fe0075eb054af9fd1cf39a35321c2d4110626cfe506411fb"
MANAGER = "novexa-postgres-backup-v1"
NAME = re.compile(r"novexa-postgres-[0-9]{8}T[0-9]{6}Z-[a-f0-9]{8}\.dump")


def now():
    return datetime.datetime.now(datetime.timezone.utc).isoformat(timespec="seconds")


def private(path, directory=False):
    st = path.lstat()
    if path.is_symlink() or st.st_uid != 0 or st.st_mode & 0o077:
        raise RuntimeError("permissoes_privadas_invalidas")
    if directory and not path.is_dir():
        raise RuntimeError("diretorio_invalido")


def log(message):
    line = now() + " " + message
    with open(DIRECTORY / "backup.log", "a", encoding="utf-8") as out:
        out.write(line + "\n")
    print(line, flush=True)


def digest(path):
    h = hashlib.sha256()
    with path.open("rb") as source:
        for block in iter(lambda: source.read(1024 * 1024), b""):
            h.update(block)
    return h.hexdigest()


def valid_backups(directory):
    result = []
    for path in sorted(directory.glob("novexa-postgres-*.dump")):
        if not NAME.fullmatch(path.name):
            continue
        try:
            private(path)
            sidecar = path.with_suffix(".dump.json")
            private(sidecar)
            meta = json.loads(sidecar.read_text())
            if (meta.get("manager") == MANAGER and meta.get("validation") == "archive-read-ok"
                    and meta.get("bytes") == path.stat().st_size
                    and meta.get("sha256") == digest(path)):
                result.append(path)
        except (OSError, ValueError, RuntimeError):
            continue
    return result


def prune(directory):
    """Só arquivos próprios verificados; preservar a última restauração comprovada."""
    baseline = directory / "recovery-baseline.json"
    try:
        private(baseline)
        record = json.loads(baseline.read_text())
        backups = valid_backups(directory)
        protected = next(p for p in backups if p.name == record["file"]
                         and digest(p) == record["sha256"] and record["restore"] == "passed")
    except (OSError, ValueError, KeyError, StopIteration, RuntimeError):
        return 0  # Sem restauração comprovada, não remover nada.
    keep = set(backups[-7:]) | {protected}
    removed = 0
    for path in backups:
        if path not in keep:
            path.unlink()
            path.with_suffix(".dump.json").unlink()
            removed += 1
    return removed


def apply_retention(directory, no_prune=False):
    """Release backups may opt out of deletion; no_prune never calls unlink logic."""
    if no_prune:
        return 0
    return prune(directory)


def run(command, **kwargs):
    result = subprocess.run(command, stderr=subprocess.DEVNULL, timeout=600, **kwargs)
    if result.returncode:
        raise RuntimeError("comando_falhou_exit_" + str(result.returncode))
    return result


def backup(no_prune=False):
    if os.geteuid() != 0:
        raise RuntimeError("requer_root")
    os.umask(0o077)
    private(DIRECTORY, directory=True)
    lock = open(DIRECTORY / "backup.lock", "a")
    try:
        fcntl.flock(lock, fcntl.LOCK_EX | fcntl.LOCK_NB)
    except BlockingIOError:
        log("SKIP backup_ja_em_execucao")
        return
    stage = "configuracao"
    try:
        private(ENV_FILE)
        private(CA_FILE)
        cfg = dict(line.split("=", 1) for line in ENV_FILE.read_text().splitlines()
                   if line and not line.startswith("#") and "=" in line)
        url = urlsplit(cfg["DB_URL"].replace("jdbc:", "", 1))
        if url.scheme != "postgresql" or not url.hostname or url.port == 6543:
            raise RuntimeError("requer_conexao_direta_ou_pooler_session")
        if shutil.disk_usage(DIRECTORY).free < 1024 ** 3:
            raise RuntimeError("menos_de_1GiB_livre")
        env = dict(os.environ, PGPASSWORD=cfg["DB_PASSWORD"], PGUSER=cfg["DB_USERNAME"],
                   PGHOST=url.hostname, PGPORT=str(url.port or 5432), PGDATABASE=url.path.lstrip("/"),
                   PGSSLMODE="verify-full", PGSSLROOTCERT="/ca.crt", PGCONNECT_TIMEOUT="15",
                   PGOPTIONS="-c default_transaction_read_only=on -c statement_timeout=300000 -c lock_timeout=5000")
        common = ["docker", "run", "--rm", "--pull=never", "--read-only", "--cap-drop=ALL",
                  "--security-opt=no-new-privileges", "--memory=256m", "--cpus=0.5", "--pids-limit=128"]
        connected = common + ["--network=bridge", "--mount", "type=bind,src=" + str(CA_FILE) + ",dst=/ca.crt,readonly"]
        for key in ["PGPASSWORD", "PGUSER", "PGHOST", "PGPORT", "PGDATABASE", "PGSSLMODE",
                    "PGSSLROOTCERT", "PGCONNECT_TIMEOUT", "PGOPTIONS"]:
            connected += ["--env", key]
        connected.append(IMAGE)
        stage = "versao_servidor"
        version = run(connected + ["psql", "-XAtw", "-v", "ON_ERROR_STOP=1", "-c",
                      "SHOW server_version"], env=env, stdout=subprocess.PIPE).stdout.decode().strip()
        if not re.fullmatch(r"17\.[0-9]+(?:[^\r\n]*)?", version):
            raise RuntimeError("revisar_cliente_para_nova_versao_servidor")
        stage = "nomes_de_roles_sem_senhas"
        roles = json.loads(run(connected + ["psql", "-XAtw", "-v", "ON_ERROR_STOP=1", "-c",
            "SELECT coalesce(json_agg(rolname ORDER BY rolname),'[]'::json) FROM pg_roles "
            "WHERE rolname !~ '^pg_' AND rolname <> 'postgres'"],
            env=env, stdout=subprocess.PIPE).stdout)
        name = "novexa-postgres-" + datetime.datetime.now(datetime.timezone.utc).strftime("%Y%m%dT%H%M%SZ")
        final = DIRECTORY / (name + "-" + uuid.uuid4().hex[:8] + ".dump")
        partial = final.with_suffix(".dump.partial")
        stage = "pg_dump"
        with partial.open("xb") as out:
            run(connected + ["pg_dump", "--no-password", "--format=custom", "--compress=6",
                             "--lock-wait-timeout=5s"], env=env, stdout=out)
            out.flush()
            os.fsync(out.fileno())
        stage = "validacao_arquivo"
        for options in [["--list"], ["--file=/dev/null"]]:
            with partial.open("rb") as source:
                run(common + ["--network=none", "-i", IMAGE, "pg_restore"] + options,
                    stdin=source, stdout=subprocess.DEVNULL)
        checksum = digest(partial)
        partial.rename(final)
        meta = {"manager": MANAGER, "created_utc": now(), "bytes": final.stat().st_size,
                "sha256": checksum, "server_version": version, "client_major": 17,
                "format": "custom", "validation": "archive-read-ok", "bootstrap_roles": roles}
        with final.with_suffix(".dump.json").open("x", encoding="utf-8") as out:
            json.dump(meta, out, indent=2)
            out.write("\n")
            out.flush()
            os.fsync(out.fileno())
        stage = "retencao"
        removed = apply_retention(DIRECTORY, no_prune=no_prune)
        log("OK file=" + final.name + " bytes=" + str(meta["bytes"]) + " sha256=" + checksum
            + " retencao=" + ("disabled" if no_prune else "scheduled")
            + " removidos=" + str(removed))
    except Exception as error:
        # Não registrar stderr, configuração, SQL, credenciais ou conteúdo do dump.
        log("ERROR stage=" + stage + " type=" + type(error).__name__
            + " revisar_acesso_versao_disco_e_permissoes")
        raise SystemExit(1)
    finally:
        lock.close()


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="Backup PostgreSQL da Novexa na VM Oracle.")
    parser.add_argument("--no-prune", action="store_true",
                        help="não remove nenhum backup anterior (modo para pré-release).")
    backup(no_prune=parser.parse_args().no_prune)
