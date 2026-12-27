# The locked box that runs students' code. See runner.py.
FROM python:3.13-slim-trixie
RUN apt-get update \
 && apt-get install -y --no-install-recommends postgresql-17 \
 && rm -rf /var/lib/apt/lists/* /var/lib/postgresql \
 && useradd --uid 20000 --user-group --no-create-home --shell /usr/sbin/nologin student \
 && install -d -o student /opt/pgtemplate \
 && setpriv --reuid=student --regid=student --clear-groups /usr/lib/postgresql/17/bin/initdb \
      -D /opt/pgtemplate -U postgres --auth=trust --encoding=UTF8 --locale=C.UTF-8 --wal-segsize=1 --no-sync >/dev/null \
 && chown -R root:root /opt/pgtemplate && chmod -R a+rX /opt/pgtemplate \
 # Nothing that lets a user become root.
 && find / -xdev -perm /6000 -type f -exec chmod a-s {} +
WORKDIR /runner
COPY compare.py harness.py runner.py relay.py sql.sh ./
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
CMD ["python", "runner.py"]
