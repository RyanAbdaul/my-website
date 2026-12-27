"""Decides whether an answer gave the same thing as the model solution.

Every function returns the small differences it had to forgive (an empty set when there are none), or None when the two
really differ. Whatever is forgiven is shown to the admin, who has the last word.
"""
import math
import re
import unicodedata

SPACES = "spaces or blank lines"
CAPITALS = "capital letters"
QUOTES = "quote marks"
PUNCTUATION = "punctuation"
NUMBERS = "how a number is written or rounded"
WORDING = "the words around the answer"
KIND = "a similar type (such as a tuple for a list)"
COLUMN_NAMES = "column names"
COLUMN_ORDER = "the order of the columns"
ROW_ORDER = "the order of the rows"
EXTRA = "extra results"

TOKEN = re.compile(r"\d+(?:\.\d+)?(?:[eE][+-]?\d+)?|\.\d+|[^\W\d_]+|\s+|.", re.S)
NUMBER = re.compile(r"\d|\.\d")
ODD_QUOTES = str.maketrans({"“": '"', "”": '"', "„": '"', "«": '"', "»": '"', "‘": "'", "’": "'", "`": "'"})
INVISIBLE = re.compile("[\u200b-\u200f\u202a-\u202e\u2060\ufeff]")


def close(a, b):
    return a == b or math.isclose(a, b, rel_tol=1e-6, abs_tol=1e-9)


# ---------------------------------------------------------------- text

def tidy(text):
    """What nobody can see on a screen never counts: line endings, spaces at the end of a line, blank lines around it."""
    text = INVISIBLE.sub("", unicodedata.normalize("NFC", text)).replace("\r\n", "\n").replace("\r", "\n").replace("\xa0", " ")
    return "\n".join(line.rstrip() for line in text.split("\n")).strip("\n")


def _tokens(text, forgive):
    if QUOTES in forgive:
        text = text.translate(ODD_QUOTES).replace('"', "'")
    if CAPITALS in forgive:
        text = text.casefold()
    text = "".join(str(unicodedata.digit(c)) if c.isdigit() and not c.isascii() and unicodedata.category(c) == "Nd" else c for c in text)
    out = []
    for token in TOKEN.findall(text):
        if SPACES in forgive and token.isspace():
            continue
        if PUNCTUATION in forgive and token in ".,!?:;،؛؟":
            continue
        # "hello world" and "helloworld" become the same, but "1 2" never becomes 12.
        if out and token.isalpha() and out[-1].isalpha():
            out[-1] += token
        else:
            out.append(token)
    return out


def _same_number(a, b):
    x, y = float(a), float(b)
    if close(x, y):
        return True
    # 3.33 and 3.3333333: the longer one rounds to the shorter one. Whole numbers are never rounded to.
    places = [len(n.partition(".")[2]) for n in (a, b)]
    if min(places) < 1 or "e" in (a + b).lower():
        return False
    return abs(x - y) <= 0.5 * 10 ** -min(places) + 1e-9


def _same_tokens(a, b, forgive):
    if len(a) != len(b):
        return False
    for x, y in zip(a, b):
        if x == y:
            continue
        if not (NUMBERS in forgive and NUMBER.match(x) and NUMBER.match(y) and _same_number(x, y)):
            return False
    return True


def text(expected, got, forgivable=(SPACES, CAPITALS, QUOTES, PUNCTUATION, NUMBERS)):
    expected, got = tidy(expected), tidy(got)
    if expected == got:
        return set()

    def equal(forgive):
        a, b = _tokens(expected, forgive), _tokens(got, forgive)
        return bool(a) and _same_tokens(a, b, forgive)

    allowed = set(forgivable)
    if not any(c.isalnum() for c in expected):
        allowed.discard(SPACES)  # a drawing made of symbols: there the spaces are the answer
    if not equal(allowed):
        return None
    # Only name what made the difference.
    needed = set(allowed)
    for one in forgivable:
        if one in needed and equal(needed - {one}):
            needed.discard(one)
    return needed


def printed(expected, got):
    """Program output. The right numbers in the right order also count when the labels are worded differently."""
    notes = text(expected, got)
    if notes is not None:
        return notes
    numbers = [[t for t in _tokens(tidy(s), {CAPITALS}) if NUMBER.match(t)] for s in (expected, got)]
    signs = [re.findall(r"-(?=\.?\d)", tidy(s)) for s in (expected, got)]
    if numbers[0] and len(signs[0]) == len(signs[1]) and _same_tokens(numbers[0], numbers[1], {NUMBERS}):
        return {WORDING}
    # "The triangle is equilateral." says what "Equilateral" says.
    want, have = ([t for t in _tokens(tidy(s), {CAPITALS, QUOTES}) if t.isalnum()] for s in (expected, got))
    if len("".join(want)) >= 3 and not numbers[0] and len(have) <= len(want) + 12:
        if any(have[i:i + len(want)] == want for i in range(len(have) - len(want) + 1)):
            return {WORDING}
    return None


# ---------------------------------------------------------------- Python values, as harness.py encodes them

def value(expected, got):
    a, b = expected[0], got[0]
    if a in "ifb" and b in "ifb":
        if a == b == "i":
            return set() if expected[1] == got[1] else None
        if a == b == "b":
            return set() if expected[1] == got[1] else None
        try:
            x, y = (float(v[1]) for v in (expected, got))
        except OverflowError:
            return None
        if not (close(x, y) or (math.isnan(x) and math.isnan(y))):
            return None
        return {KIND} if "b" in (a, b) else set()
    if a == b == "n":
        return set()
    if a == b == "s":
        return text(expected[1], got[1], (SPACES, CAPITALS, QUOTES))
    if a in "lt" and b in "lt":
        notes = _in_order(expected[1], got[1], value)
        return notes if notes is None or a == b else notes | {KIND}
    if a == b == "S":
        return _any_order(expected[1], got[1], value)
    if a == b == "d":
        return _any_order(expected[1], got[1], lambda x, y: _in_order(x, y, value))
    if a == b == "o":
        return text(expected[1], got[1], (SPACES, CAPITALS, QUOTES))
    return None


def _in_order(expected, got, same):
    if len(expected) != len(got):
        return None
    notes = set()
    for a, b in zip(expected, got):
        found = same(a, b)
        if found is None:
            return None
        notes |= found
    return notes


def _any_order(expected, got, same):
    if len(expected) != len(got) or len(expected) > 2000:
        return None
    left, notes = list(got), set()
    for a in expected:
        # An exact partner first, so a near one is not used up by the wrong row.
        found = [(i, same(a, b)) for i, b in enumerate(left)]
        found = [(len(n), i, n) for i, n in found if n is not None]
        if not found:
            return None
        _, i, n = min(found, key=lambda f: f[:2])
        notes |= n
        del left[i]
    return notes


def show(v):
    kind = v[0]
    if kind == "n":
        return "None"
    if kind in "ifo":
        return v[1]
    if kind == "b":
        return "True" if v[1] else "False"
    if kind == "s":
        return repr(v[1])
    inner = [show(x) for x in v[1]] if kind != "d" else [f"{show(k)}: {show(x)}" for k, x in v[1]]
    if kind == "l":
        return "[" + ", ".join(inner) + "]"
    if kind == "t":
        return "(" + ", ".join(inner) + ("," if len(inner) == 1 else "") + ")"
    return "{" + ", ".join(inner) + "}" if inner or kind == "d" else "set()"


# ---------------------------------------------------------------- SQL tables: {"columns": [...], "rows": [[...]]}

def _cell(a, b):
    if a is None or b is None:
        return set() if a is b else None
    if a == b:
        return set()
    try:
        return set() if close(float(a), float(b)) else None
    except ValueError:
        return text(a, b, (SPACES, CAPITALS))


def table(expected, got, ordered):
    """`ordered`: True when the order of the rows was asked for, None when that isn't known."""
    ec, gc = ([c.casefold() for c in t["columns"]] for t in (expected, got))
    if len(ec) != len(gc):
        return None
    ways = [(range(len(gc)), set() if ec == gc else {COLUMN_NAMES})]
    if ec != gc and sorted(ec) == sorted(gc) and len(set(ec)) == len(ec):
        ways.insert(0, ([gc.index(c) for c in ec], {COLUMN_ORDER}))
    row = lambda a, b: _in_order(a, b, _cell)
    for order, notes in ways:
        rows = [[r[i] for i in order] for r in got["rows"]]
        found = _in_order(expected["rows"], rows, row)
        if found is not None:
            return found | notes
        if ordered is not True:
            found = _any_order(expected["rows"], rows, row)
            if found is not None:
                return found | notes | ({ROW_ORDER} if ordered is None else set())
    return None
