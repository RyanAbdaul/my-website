"""Runs one answer for one case, as a user without any rights, and writes what happened as JSON.

Nothing here is trusted: the student's code runs in this very process. It never holds the expected result.
"""
import ast
import builtins
import io
import json
import os
import re
import sys
import traceback

LIMIT = 100_000

# LeetCode imports these by itself, so answers copied from there come without them.
PRELUDE = """
from typing import *
from collections import *
from functools import *
from itertools import *
from heapq import *
from bisect import *
from math import inf
import collections, functools, itertools, heapq, bisect, math, string, random, re, os, sys
"""


class TooMuch(Exception):
    pass


class Printed(io.TextIOBase):
    encoding = "utf-8"

    def __init__(self):
        self.parts, self.size = [], 0

    def writable(self):
        return True

    def write(self, text):
        self.size += len(text)
        if self.size > LIMIT:
            raise TooMuch("The program printed too much.")
        self.parts.append(text)
        return len(text)

    def take(self):
        text, self.parts, self.size = "".join(self.parts), [], 0
        return text


def encode(value, depth=0):
    if depth > 40:
        return ["o", "…"]
    if value is None:
        return ["n"]
    if isinstance(value, bool):
        return ["b", bool(value)]
    if isinstance(value, int):
        return ["i", int.__repr__(value)] if abs(value) < 10 ** 4000 else ["o", "a huge number"]
    if isinstance(value, float):
        return ["f", float.__repr__(value)]
    if isinstance(value, str):
        return ["s", str.__str__(value)[:LIMIT]]
    if isinstance(value, dict):
        return ["d", [[encode(k, depth + 1), encode(v, depth + 1)] for k, v in value.items()]]
    if isinstance(value, tuple):
        return ["t", [encode(v, depth + 1) for v in value]]
    if isinstance(value, (set, frozenset)):
        return ["S", [encode(v, depth + 1) for v in value]]
    if isinstance(value, (list, collections_deque)) or type(value).__name__ in ("dict_keys", "dict_values", "dict_items"):
        return ["l", [encode(v, depth + 1) for v in value]]
    return ["o", re.sub(r" at 0x[0-9a-fA-F]+", "", repr(value))[:2000]]


def names_set(tree):
    """Names a piece of code sets at the top level."""
    found = set()
    for node in tree.body:
        targets = node.targets if isinstance(node, ast.Assign) else [node.target] if isinstance(node, ast.AnnAssign) else []
        for target in targets:
            found |= {n.id for n in ast.walk(target) if isinstance(n, ast.Name)}
    return found


def leave_out_given(tree, given, typed):
    """The task gave `year`, and the student began with their own `year = 2024`: ours counts. Only the first time, and only
    for a plain value (or for asking the user, when this case has nobody typing)."""
    left, body = set(given), []
    for node in tree.body:
        names = names_set(ast.Module([node], []))
        if names and names <= left and node.value is not None:
            try:
                ast.literal_eval(node.value)
                plain = True
            except (ValueError, TypeError, SyntaxError, MemoryError, RecursionError):
                plain = not typed and any(isinstance(n, ast.Name) and n.id == "input" for n in ast.walk(node.value))
            if plain:
                left -= names
                continue
        body.append(node)
    tree.body = body
    return tree


def parse(code):
    """Forgives what copying from a phone, a chat or a book adds to code."""
    code = code.replace("\ufeff", "").replace("\u200b", "").replace("\xa0", " ").replace("\r\n", "\n")
    fence = re.fullmatch(r"\s*```[\w+-]*\n(.*?)\n?```\s*", code, re.S)
    if fence:
        code = fence.group(1)
    fixes = [
        lambda c: c,
        lambda c: c.expandtabs(4),
        lambda c: c.expandtabs(4).translate(str.maketrans("“”„‘’", "\"\"\"''")),
        lambda c: re.sub(r"^(>>> ?|\.\.\. ?)", "", c, flags=re.M),
        lambda c: __import__("textwrap").dedent(c.expandtabs(4)),
    ]
    first = None
    for fix in fixes:
        try:
            return ast.parse(fix(code), "answer.py")
        except SyntaxError as error:
            first = first or error
    raise first


def explain(error):
    if isinstance(error, SyntaxError):
        return f"{type(error).__name__}: {error.msg} (line {error.lineno})"
    lines = [f.lineno for f in traceback.extract_tb(error.__traceback__) if f.filename == "answer.py"]
    message = str(error)[:1000]
    return type(error).__name__ + (f": {message}" if message else "") + (f" (line {lines[-1]})" if lines else "")


def main():
    global collections_deque
    from collections import deque as collections_deque

    with open("/proc/self/oom_score_adj", "w") as f:
        f.write("1000")  # when memory runs out, this program goes first and never the service
    job = json.load(sys.stdin)
    typed = job.get("typed") or ""
    result_pipe = os.fdopen(os.dup(1), "w", encoding="utf-8")
    nothing = os.open(os.devnull, os.O_RDWR)
    for fd in (0, 1, 2):
        os.dup2(nothing, fd)

    out = Printed()
    sys.stdout, sys.stderr = out, io.StringIO()
    sys.stdin = io.StringIO(typed if typed.endswith("\n") or not typed else typed + "\n")
    sys.argv = ["answer.py"]
    sys.setrecursionlimit(5000)

    def ask(prompt=""):
        # The words of the question are the student's own, so they are not part of the output.
        line = sys.stdin.readline()
        if not line:
            raise EOFError("the program asked for more input than the task needs")
        return line.rstrip("\n")

    builtins.input = ask

    world = {"__name__": "__main__", "__builtins__": builtins}
    exec(PRELUDE, world)
    result = {"printed": "", "error": None, "after": []}

    def finish():
        json.dump(result, result_pipe)
        result_pipe.flush()
        os._exit(0)

    given = set()
    try:
        before = ast.parse(job.get("before") or "", "before.py")
        exec(compile(before, "before.py", "exec"), world)
        given = names_set(before)
    except BaseException as error:
        result["setup_error"] = explain(error)
        finish()
    out.take()

    # A sample file that is already there stays as it is, when the student's program starts by making its own.
    fresh, real_open = {os.path.realpath(f) for f in os.listdir(".")}, io.open

    def careful_open(file, mode="r", *args, **kwargs):
        path = os.path.realpath(file) if isinstance(file, (str, os.PathLike)) else None
        if path in fresh:
            if any(c in mode for c in "wxa"):
                return real_open(os.devnull, mode.replace("x", "w"), *args, **kwargs)
            fresh.discard(path)
        return real_open(file, mode, *args, **kwargs)

    builtins.open = io.open = careful_open

    try:
        exec(compile(leave_out_given(parse(job["code"]), given, typed), "answer.py", "exec"), world)
    except SystemExit:
        pass
    except BaseException as error:
        result["error"] = explain(error)
    result["printed"] = out.take()

    if job.get("after"):
        # A plain function instead of the method in `class Solution` is the same work.
        if "Solution" not in world:
            class Solution:
                def __getattr__(self, name):
                    if name in world:
                        return world[name]
                    raise AttributeError(f"there is no Solution class or {name} function")
            world["Solution"] = Solution
        source = job["after"]
        for node in ast.parse(source, "after.py").body:
            item = {"what": ast.get_source_segment(source, node), "shown": isinstance(node, ast.Expr)}
            try:
                if item["shown"]:
                    item["value"] = encode(eval(compile(ast.Expression(node.value), "after.py", "eval"), world))
                else:
                    exec(compile(ast.Module([node], []), "after.py", "exec"), world)
            except BaseException as error:
                item["error"], item["kind"] = explain(error), type(error).__name__
            item["printed"] = out.take()
            result["after"].append(item)
    finish()


main()
