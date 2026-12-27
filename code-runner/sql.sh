#!/bin/sh
# Starts a private PostgreSQL for one answer, runs the prepared script in it, and prints everything it returned.
set -e
echo 1000 > /proc/self/oom_score_adj # when memory runs out, this goes first and never the service
cp -r /opt/pgtemplate ./data
chmod 700 ./data
LC_ALL=C.UTF-8 /usr/lib/postgresql/17/bin/pg_ctl -D ./data -w -t 10 -l /dev/null -s \
  -o "-k $PWD -c listen_addresses= -c fsync=off -c autovacuum=off -c shared_buffers=16MB -c max_connections=10 -c shared_memory_type=mmap -c dynamic_shared_memory_type=mmap" start
exec psql -X -q -h "$PWD" -U postgres -d postgres -f script.sql 2>&1
