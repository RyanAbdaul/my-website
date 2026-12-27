"""Runs a student's answer and the model solution on the same inputs and says whether they agree.

One JSON line in, one JSON line out, over a Unix socket (RUNNER_SOCKET). Never over a network: the student's code would have it too.

This process is root inside a container that has no network, no secrets and a read-only disk. Everything written by a
student runs as the user "student", one answer at a time, and all of its processes and files are gone before the next one.
"""
import json
import os
import re
import resource
import selectors
import shutil
import signal
import socket
import subprocess
import sys
import time

import compare

HERE = os.path.dirname(os.path.abspath(__file__))
WORK = "/work"
STUDENT = 20000
SECONDS = 5
SQL_SECONDS = 12  # a fresh database has to start as well
MEMORY = 512 * 1024 * 1024
OUTPUT = 2_000_000
SHOWN = 4_000
REQUEST = 8_000_000

PASSED, LOOSE, FAILED, UNCHECKED = "PASSED", "PASSED_LOOSELY", "FAILED", "UNCHECKED"
TOO_SLOW = f"It was still running after {SECONDS} seconds. It may never end, or it is too slow."
DIED = "The program was stopped. It may have used too much memory."


# ---------------------------------------------------------------- one locked run

def _limits(memory):
    def apply():
        resource.setrlimit(resource.RLIMIT_CORE, (0, 0))
        resource.setrlimit(resource.RLIMIT_FSIZE, (50_000_000, 50_000_000))
        resource.setrlimit(resource.RLIMIT_NPROC, (64, 64))
        resource.setrlimit(resource.RLIMIT_NOFILE, (256, 256))
        if memory:
            resource.setrlimit(resource.RLIMIT_AS, (memory, memory))
    return apply


def _as_student(command, cwd=WORK):
    subprocess.run(command, user=STUDENT, group=STUDENT, extra_groups=[], cwd=cwd, env={"PATH": "/usr/bin:/bin"},
                   stdin=subprocess.DEVNULL, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL, timeout=30)


def _end_everything(process):
    """Ends all the student started, including what detached itself: as process 1 this service inherits every orphan."""
    _as_student(["/bin/sh", "-c", "kill -9 -1"])
    process.wait()
    until = time.monotonic() + 20
    while time.monotonic() < until:
        try:
            if os.waitpid(-1, os.WNOHANG)[0] == 0:
                time.sleep(0.01)
                _as_student(["/bin/sh", "-c", "kill -9 -1"])
        except ChildProcessError:
            return
    raise RuntimeError("some processes would not end")


def locked(command, sent, files, seconds, memory=MEMORY):
    """Returns (output, "slow" | "died" | None)."""
    box = os.path.join(WORK, "box")
    os.makedirs(box)
    os.chmod(box, 0o711)  # root has no special rights over files here, and has to step in before it becomes the student
    for name, content in files.items():
        with open(os.path.join(box, name), "w", encoding="utf-8") as f:
            f.write(content)
        os.chmod(os.path.join(box, name), 0o644)
    os.chown(box, STUDENT, STUDENT)
    process = subprocess.Popen(
        command, cwd=box, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.DEVNULL, start_new_session=True,
        user=STUDENT, group=STUDENT, extra_groups=[], preexec_fn=_limits(memory),
        env={"PATH": "/usr/lib/postgresql/17/bin:/usr/local/bin:/usr/bin:/bin", "HOME": box, "TMPDIR": box, "LANG": "C.UTF-8", "TZ": "UTC"})
    try:
        return _talk(process, sent.encode(), time.monotonic() + seconds)
    finally:
        process.stdin.close()
        process.stdout.close()
        _end_everything(process)
        _as_student(["/bin/sh", "-c", f"chmod -R u+rwx {box}; rm -rf {box}/* {box}/.[!.]* {box}/..?*"])
        os.chown(box, 0, 0)
        shutil.rmtree(box)


def _talk(process, sent, until):
    out, at = bytearray(), 0
    os.set_blocking(process.stdin.fileno(), False)
    with selectors.DefaultSelector() as ready:
        ready.register(process.stdout, selectors.EVENT_READ)
        ready.register(process.stdin, selectors.EVENT_WRITE)
        while True:
            left = until - time.monotonic()
            if left <= 0:
                return "", "slow"
            for key, _ in ready.select(left):
                if key.fileobj is process.stdin:
                    try:
                        at += os.write(process.stdin.fileno(), sent[at:at + 65536])
                    except BlockingIOError:
                        continue
                    except BrokenPipeError:
                        at = len(sent)
                    if at >= len(sent):
                        ready.unregister(process.stdin)
                        process.stdin.close()
                    continue
                piece = os.read(process.stdout.fileno(), 65536)
                if not piece:
                    return out.decode("utf-8", "replace"), None if out else "died"
                out += piece
                if len(out) > OUTPUT:
                    return "", "died"


# ---------------------------------------------------------------- Python

def run_python(code, case):
    job = json.dumps({"code": code, **case})
    output, problem = locked([sys.executable, "-I", "-B", os.path.join(HERE, "harness.py")], job, {}, SECONDS)
    if problem:
        return {"stopped": TOO_SLOW if problem == "slow" else DIED}
    try:
        result = json.loads(output)
        # The student's program could have written this itself, so only the expected shape gets through.
        assert isinstance(result["printed"], str) and isinstance(result["after"], list)
        for item in result["after"]:
            compare.show(item["value"]) if "value" in item else None
        return result
    except (ValueError, KeyError, TypeError, IndexError, AssertionError, RecursionError):
        return {"stopped": DIED}


def check_python(model, answer, case):
    lines, notes = [], set()
    if answer.get("stopped"):  # what the model solution gave is still worth seeing
        _, _, lines, _ = check_python(model, {"printed": "", "error": answer["stopped"], "after": []}, case)
        return FAILED, answer["stopped"], lines, set()

    def add(what, expected, got, found, hint=None):
        lines.append({"what": what, "expected": expected[:SHOWN], "got": got[:SHOWN], "notes": sorted(found or ()),
                      "result": FAILED if found is None else LOOSE if found else PASSED, "hint": hint})
        notes.update(found or ())

    if not case.get("after"):
        if answer["error"]:
            # What it printed before it stopped is still worth seeing.
            add("Output", model["printed"], answer["printed"], None)
            return FAILED, answer["error"], lines, notes
        add("Output", model["printed"], answer["printed"], compare.printed(model["printed"], answer["printed"]))
    else:
        got = answer["after"] + [{"error": "It stopped before this.", "printed": ""}] * len(model["after"])
        for want, have in zip(model["after"], got):
            if not want["shown"] and "error" not in want and "error" not in have and not want["printed"].strip():
                continue
            if "error" in want or "error" in have:
                same = "error" in want and "error" in have and want.get("kind") == have.get("kind")
                add(want["what"], _told(want), _told(have), set() if same else None)
                continue
            found = compare.value(want["value"], have["value"]) if want["shown"] and "value" in have else set()
            hint = None
            if want["printed"].strip():
                shown = compare.printed(want["printed"], have["printed"])
                found = None if found is None or shown is None else found | shown
            elif found is None and have["value"] == ["n"] and have["printed"].strip():
                hint = "It prints the answer instead of returning it."
            add(want["what"], _told(want), _told(have), found, hint)
    failed = any(line["result"] == FAILED for line in lines)
    error = answer["error"] if failed else None
    if answer["error"] and not failed:
        notes.add("the rest of the program, which stopped with " + answer["error"][:300])
    return (FAILED if failed else LOOSE if notes else PASSED), error, lines, notes


def _told(item):
    if "error" in item:
        return item["error"]
    value = compare.show(item["value"]) if item.get("shown") and "value" in item else ""
    printed = item["printed"].rstrip("\n")
    if printed and value in ("", "None"):
        return printed
    return f"{value}\n{printed}" if printed else value


# ---------------------------------------------------------------- SQL

CELL, ROW, NULL, START, AFTER = "\x1f", "\x1e", "\x02", "\x03answer\x03", "\x03after\x03"
LAYOUT = (f"\\set VERBOSITY terse\n\\set ON_ERROR_STOP off\n\\pset pager off\n\\pset format unaligned\n\\pset fieldsep '{CELL}'\n"
          f"\\pset recordsep '{ROW}'\n\\pset null '{NULL}'\n\\pset footer on\n\\pset tuples_only off\n\\pset expanded off\nRESET ALL;\nRESET ROLE;\n")
# Answers copied from LeetCode are often written for MySQL.
MYSQL = """
CREATE FUNCTION public.ifnull(anycompatible, anycompatible) RETURNS anycompatible LANGUAGE sql IMMUTABLE AS 'SELECT COALESCE($1, $2)';
CREATE FUNCTION public.if(boolean, anycompatible, anycompatible) RETURNS anycompatible LANGUAGE sql IMMUTABLE AS 'SELECT CASE WHEN $1 THEN $2 ELSE $3 END';
"""
ERROR = re.compile(r"^psql:[^\n]*?:(\d+): (ERROR|FATAL|error):\s*(.*)$", re.M)
FOOTER = re.compile(r"(?:^|(?<=\x1e))\(\d+ rows?\)\n")


def strip_comments(sql):
    return re.sub(r"--[^\n]*|/\*.*?\*/", " ", sql, flags=re.S)


def tidy_sql(code):
    code = code.replace("\ufeff", "").replace("\u200b", "").replace("\xa0", " ").translate(str.maketrans("“”‘’", "\"\"''"))
    fence = re.fullmatch(r"\s*```\w*\n(.*?)\n?```\s*", code, re.S)
    code = (fence.group(1) if fence else code).rstrip()
    # The last ; is often forgotten.
    last = strip_comments(code).rstrip()
    return code if last.endswith(";") or last.rsplit("\n", 1)[-1].lstrip().startswith("\\") else code + "\n;"


def run_sql(code, case):
    first = run_sql_once(code, case)
    if first.get("stopped") or not any("error" in r for r in first["results"]) or not re.search(r"[`\"]", code):
        return first
    # MySQL reads "text" as text and `name` as a name; PostgreSQL does not.
    second = run_sql_once(re.sub(r'"([^"\n]*)"', lambda m: "'" + m.group(1).replace("'", "''") + "'", code).replace("`", ""), case)
    if not second.get("stopped") and not any("error" in r for r in second["results"]):
        second["mysql"] = True
        return second
    return first


def run_sql_once(code, case):
    script = "\n".join([MYSQL, case.get("before") or "", LAYOUT, f"\\echo '{START}'", tidy_sql(code), "\\echo", LAYOUT,
                        f"\\echo '{AFTER}'", case.get("after") or ""])
    output, problem = locked(["/bin/sh", os.path.join(HERE, "sql.sh")], "", {"script.sql": script}, SQL_SECONDS, memory=None)
    if problem:
        return {"stopped": TOO_SLOW if problem == "slow" else DIED}
    setup, _, rest = output.partition(START + "\n")
    if not rest and START not in output:
        return {"stopped": DIED}
    problem = ERROR.search(setup)
    if problem:
        return {"setup_error": problem.group(3)}
    answer, found, after = rest.partition(AFTER + "\n")
    return {"results": _results(answer), "after": _results(after) if found else []}


def _results(output):
    out, at = [], 0
    while at < len(output):
        footer, error = FOOTER.search(output, at), ERROR.search(output, at)
        if error and (not footer or error.start() < footer.start()):
            out.append({"error": error.group(3)})
            at = error.end() + 1
        elif footer:
            lines = output[at:footer.start()].lstrip("\n").split(ROW)
            rows = [line.split(CELL) for line in lines if line != ""] if len(lines) > 1 else [[""]]
            out.append({"columns": rows[0], "rows": [[None if c == NULL else c for c in r] for r in rows[1:]]})
            at = footer.end()
        else:
            break
    return out


def orders(solution, count):
    """For each result of the model solution: was an order asked for? None for all when that can't be matched up."""
    queries = [q for q in strip_comments(solution).split(";") if re.match(r"\s*(select|with|table|values)\b", q, re.I)]
    asked = [bool(re.search(r"\border\s+by\b(?![^()]*\))", q, re.I)) for q in queries]
    if len(asked) == count:
        return asked
    return [None if any(asked) else False] * count


def check_sql(solution, model, answer, case):
    if answer.get("stopped"):
        _, _, lines, _ = check_sql(solution, model, {"results": [], "after": []}, case)
        return FAILED, answer["stopped"], lines, set()
    lines, notes = [], set()
    errors = [r["error"] for r in answer["results"] if "error" in r]
    model_errors = [r["error"] for r in model["results"] if "error" in r]

    def add(what, want, have, found):
        lines.append({"what": what, "expected": _table(want), "got": _table(have) if have else "Nothing", "notes": sorted(found or ()),
                      "result": FAILED if found is None else LOOSE if found else PASSED, "hint": None})
        notes.update(found or ())

    def same(want, have, ordered):
        if "error" in want or "error" in have:
            return set() if "error" in want and "error" in have else None
        return compare.table(want, have, ordered)

    if case.get("after"):
        asked = orders(case["after"], sum("error" not in r for r in model["after"]))
        for i, want in enumerate(model["after"]):
            have = answer["after"][i] if i < len(answer["after"]) else None
            add("Afterwards", want, have, same(want, have, asked[0] if len(set(asked)) == 1 else None) if have else None)
    else:
        wanted = [r for r in model["results"] if "error" not in r]
        given = [r for r in answer["results"] if "error" not in r]
        asked, at = orders(solution, len(wanted)), 0
        for i, want in enumerate(wanted):
            # The student may look at the table in between, so the next result that fits is the answer.
            found = next(((j, s) for j in range(at, len(given)) if (s := same(want, given[j], asked[i])) is not None), None)
            what = f"Result {i + 1}" if len(wanted) > 1 else "Result"
            if found:
                add(what, want, given[found[0]], found[1])
                at = found[0] + 1
            else:
                add(what, want, given[at] if at < len(given) else None, None)
        if len(given) > len(wanted) and all(line["result"] != FAILED for line in lines):
            notes.add(compare.EXTRA)
    if answer.get("mysql"):
        notes.add("MySQL quote marks")
    failed = any(line["result"] == FAILED for line in lines)
    error = errors[0] if errors and len(errors) > len(model_errors) else None
    if error and not failed:
        notes.add("a part that stopped with: " + error[:300])
    return (FAILED if failed else LOOSE if notes else PASSED), error if failed else None, lines, notes


def _table(result):
    if "error" in result:
        return "ERROR: " + result["error"]
    rows = [result["columns"]] + [["NULL" if c is None else c for c in r] for r in result["rows"][:50]]
    widths = [min(40, max(len(r[i]) if i < len(r) else 0 for r in rows)) for i in range(len(rows[0]))]
    text = [" | ".join(c.ljust(w) for c, w in zip(r, widths)).rstrip() for r in rows]
    text.insert(1, "-+-".join("-" * w for w in widths))
    if len(result["rows"]) > 50:
        text.append(f"… {len(result['rows'])} rows")
    return "\n".join(text)[:SHOWN]


# ---------------------------------------------------------------- the whole check

def check(request):
    language, solution, code, cases = (request[k] for k in ("language", "solution", "code", "cases"))
    run = {"python": run_python, "sql": run_sql}.get(language)
    if not run or not cases or not (solution or "").strip():
        return {"result": UNCHECKED, "reason": "There is nothing to run for this assignment.", "cases": []}
    out, notes, results = [], set(), set()
    for case in cases:
        model = run(solution, case)
        if model.get("setup_error"):
            return {"result": UNCHECKED, "reason": "The part that runs first has an error: " + model["setup_error"], "cases": out}
        trouble = model.get("stopped") or model.get("error")
        if trouble:
            return {"result": UNCHECKED, "reason": "The model solution itself doesn't run: " + trouble, "cases": out}
        answer = run(code, case)
        verdict = check_python(model, answer, case) if language == "python" else check_sql(solution, model, answer, case)
        result, error, lines, found = verdict
        out.append({"result": result, "before": case.get("before"), "typed": case.get("typed"), "error": error, "lines": lines})
        notes |= found
        results.add(result)
        if answer.get("stopped"):
            break  # the next case would only wait as long again
    result = FAILED if FAILED in results else LOOSE if LOOSE in results else PASSED
    return {"result": result, "reason": None, "notes": sorted(notes) if result != FAILED else [], "cases": out}


# ---------------------------------------------------------------- the service

def listen():
    path = os.environ["RUNNER_SOCKET"]
    # Only the backend's group may knock; the student's user can't even see the socket.
    group = int(os.environ["RUNNER_GROUP"])
    os.chown(os.path.dirname(path), 0, group)
    os.chmod(os.path.dirname(path), 0o750)
    if os.path.exists(path):
        os.unlink(path)
    server = socket.socket(socket.AF_UNIX, socket.SOCK_STREAM)
    server.bind(path)
    os.chown(path, 0, group)
    os.chmod(path, 0o660)
    server.listen(8)
    return server


def main():
    signal.signal(signal.SIGTERM, lambda *_: sys.exit(0))
    shutil.rmtree(os.path.join(WORK, "box"), ignore_errors=True)
    server = listen()
    print("Ready.", flush=True)
    while True:
        connection, _ = server.accept()
        with connection:
            connection.settimeout(30)
            try:
                line = connection.makefile("rb").readline(REQUEST)
                if not line.strip():
                    continue  # only asking whether it is up
                started = time.monotonic()
                answer = check(json.loads(line))
                print(f"{answer['result']} in {time.monotonic() - started:.1f}s", flush=True)
            except Exception as error:  # one strange answer must not stop the next student's check
                print(f"Trouble: {type(error).__name__}: {error}", flush=True)
                answer = {"result": UNCHECKED, "reason": "The checker ran into a problem with this answer.", "cases": []}
            try:
                connection.sendall(json.dumps(answer).encode() + b"\n")
            except OSError:
                pass
        if os.path.exists(os.path.join(WORK, "box")):
            sys.exit("Something was left behind. Starting again with an empty disk.")


if __name__ == "__main__":
    main()
