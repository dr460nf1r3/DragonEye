// Writes the results of the JavaScript engine for the tests of DashboardRegex. Node.js 22 made the present files:
//   node core/dashboard/src/test/node/javascript-regex.js && nix fmt
const fs = require("fs");
const path = require("path");

const SEED = 20261228;
const RANDOM_CASES = 12000;
// Most of the random patterns are not valid, and a few of them are enough.
const KEPT_REFUSALS = 0.2;

const T = (name, pattern, ...texts) => ({ name, pattern, texts });
const L = [
  T("look-ahead", "/web(?=-\\d)/", "web-1 web-x"),
  T("negative look-ahead", "/^(?!prod).*$/", "prod-1", "test-1"),
  T("look-behind", "/(?<=job=)\\w+/", "job=node", "x=node"),
  T("negative look-behind", "/(?<!\\$)\\b\\d+/", "$12 34"),
  T("look-behind with groups", "/(?<=(\\d+)(\\d+))$/", "1053"),
  T("group in a look-ahead", "/(?=(a+))a*b\\1/", "baaabac"),
  T("group in a negative look-ahead", "/(?!(a)b)a/", "a"),
  T("reference", "/(\\w)\\1/", "hello", "abc"),
  T("named reference", "/(?<c>\\w)-\\k<c>/", "a-a", "a-b"),
  T("reference to an open group", "/(a\\1)/", "aa"),
  T("reference to a later group", "/\\2(a)(b)/", "ab"),
  T("reference without a group", "/a\\1/", "a\u0001", "a1"),
  T("reference to a group that found nothing", "/(?:(a)|b)\\1/", "b"),
  T("groups start empty in each round", "/(?:(a)|(b))*/", "ab"),
  T("nested rounds", "/(z)((a+)?(b+)?(c))*/", "zaacbbbcac"),
  T("empty rounds", "/(a*)*/", "b"),
  T("empty choice", "/(|a)*/", "aa"),
  T("empty choice, once or more", "/(|a)+/", "aa"),
  T("named groups", "/(?<text>\\w+)-(?<value>\\d+)/", "web-12", "web"),
  T("name with underscore and dollar", "/(?<_a$1>x)/", "x"),
  T("lazy", "/<.+?>/g", "<a><b>"),
  T("counted", "/^\\d{2,3}?$/", "1", "12", "123", "1234"),
  T("counted groups", "/(?:ab){2}/", "abab", "ab"),
  T("brace as text", "/a{,2}/", "a{,2}", "aa"),
  T("braces as text", "/{a}/", "{a}"),
  T("open brace", "/x{1/", "x{1"),
  T("bracket as text", "/a]/", "a]"),
  T("empty set", "/a[]/", "a"),
  T("any sign", "/a[^]b/", "a\nb"),
  T("set in a set", "/[a[b]]/", "a]", "[]", "b"),
  T("intersection signs", "/[a&&b]+/", "a&b"),
  T("POSIX name", "/[[:alpha:]]/", "a]", "b", "x"),
  T("range with a class", "/[\\w-.]+/", "a-b.c d"),
  T("backspace", "/[\\b]/", "\b", "b"),
  T("dot and line ends", "/a.b/g", "a\nb a\rb a\u2028b a\u0085b axb"),
  T("dot with s", "/a.b/s", "a\nb"),
  T("end and a last line end", "/a$/", "a\n", "a"),
  T("end with m", "/a$/gm", "a\nba\r\na"),
  T("start with m", "/^a/gm", "a\na\ra\u2029ab"),
  T("ASCII digits", "/\\d/", "\u0663", "3"),
  T("ASCII words", "/\\w+/g", "größe x_1"),
  T("word borders", "/\\bx/g", "äx x"),
  T("spaces", "/\\s/g", "a\u00a0b\ufeffc\u2003d\u180ee\u000bf\u0085"),
  T("not a space", "/\\S+/", "\u00a0ä\u00a0"),
  T("ignores the case", "/größe/i", "GRÖSSE", "GRÖßE", "Größe"),
  T("case of a set", "/[a-z]+/i", "ABC"),
  T("case of a negative set", "/[^x]/i", "X", "y"),
  T("Kelvin sign", "/k/i", "\u212a"),
  T("long s", "/s/i", "\u017f"),
  T("Greek sigma", "/σ/gi", "Σσς"),
  T("case of a reference", "/(a)\\1/i", "aA"),
  T("escapes of RE2", "/\\Aa\\z/", "Aaz", "a"),
  T("quoted text", "/\\Qa.b\\E/", "Qa.bE", "a.b"),
  T("bell", "/\\a/", "\u0007", "a"),
  T("Unicode class", "/\\p{L}/", "p{L}", "x"),
  T("codes", "/\\x41\\u0042\\103/", "ABC"),
  T("codes that are not complete", "/\\x4\\u12/", "x4u12"),
  T("octal and digits", "/\\08\\377/", "\u00008ÿ"),
  T("control sign", "/\\cJ/", "\n"),
  T("control sign without a letter", "/\\c1/", "\\c1"),
  T("two units of a sign", "/^.$/", "😀", "x"),
  T("set with units", "/[😀]/", "😀"),
  T("quantified look-ahead", "/(?=a)*b/", "b"),
  T("sticky", "/a/y", "ba", "ab"),
  T("sticky and global", "/a/gy", "aaba"),
  T("empty places", "/x*/g", "axb"),
  T("choice in order", "/a|ab/", "ab"),
  T("name k without groups", "/\\k<a>/", "k<a>"),
  T("slash in the middle", "/a/b/", "a/b"),
  T("without slashes", "web|db", "web", "web2", "xdb", "x"),
  T("without slashes, reference", "(.)\\1", "aa", "ab"),
  T("escaped signs", "/\\/\\-\\#\\_/", "/-#_"),
  T("ranges that overlap", "/[a-cb-x]/", "w", "z"),
  T("parenthesis in a set", "/(a)[(]\\2/", "a(\u0002", "a("),
  ...[
    "/(/",
    "/)/",
    "/[/",
    "/a**/",
    "/*/",
    "/{1}/",
    "/a{2,1}/",
    "/[b-a]/",
    "/\\/",
    "/(?i)a/",
    "/(?P<a>x)/",
    "/(?>a)/",
    "/a++/",
    "/(?<a>x)(?<a>y)/",
    "/(?<1>x)/",
    "/(?<a>x)\\k<b>/",
    "/(?<a>x)\\k/",
    "/(?<=a)*/",
    "/a/gg",
    "/a/u",
    "/a/v",
    "/a/d",
    "/a/ig",
  ].map((p) => T("refused", p, "a")),
];
function js(s) {
  if (s[0] != "/") return new RegExp(`^${s}$`);
  const m = s.match(/^\/(.*?)\/(g?i?m?y?s?)$/);
  if (!m) throw 1;
  return new RegExp(m[1], m[2]);
}
function found(p, t) {
  let r;
  try {
    r = js(p);
  } catch (e) {
    return null;
  }
  const f = r.flags;
  const all = f.includes("g")
    ? [...t.matchAll(r)]
    : [r.exec(t)].filter(Boolean);
  return all.map((m) => ({
    at: m.index,
    groups: [...m].map((g) => (g === undefined ? null : g)),
    ...(m.groups
      ? {
          named: Object.fromEntries(
            Object.entries(m.groups).map(([k, v]) => [
              k,
              v === undefined ? null : v,
            ]),
          ),
        }
      : {}),
  }));
}

let seed = SEED;
// mulberry32
const rnd = (n) => {
  seed = (seed + 0x6d2b79f5) | 0;
  let t = Math.imul(seed ^ (seed >>> 15), 1 | seed);
  t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
  return ((t ^ (t >>> 14)) >>> 0) % n;
};
const pick = (a) => a[rnd(a.length)];
const atoms = [
  "a",
  "a",
  "b",
  "b",
  "a",
  "b",
  ".",
  "\\1",
  "\\w",
  "a",
  "b",
  "A",
  "é",
  "É",
  "1",
  "-",
  "_",
  " ",
  "\n",
  ".",
  "\\d",
  "\\w",
  "\\W",
  "\\s",
  "\\S",
  "\\D",
  "\\b",
  "\\B",
  "^",
  "$",
  "[ab]",
  "[^a]",
  "[a-c]",
  "[^\\w]",
  "[\\d-x]",
  "[]",
  "[^]",
  "[\\b]",
  "[a\\]]",
  "\\1",
  "\\2",
  "\\3",
  "\\k<n>",
  "\\n",
  "\\x61",
  "\\u0062",
  "\\0",
  "\\101",
  "\\8",
  "\\c",
  "\\cA",
  "\\-",
  "{",
  "}",
  "]",
  "{1",
  "{,2}",
  "ſ",
  "K",
  "ß",
  "\\p",
  "[A-z]",
  "[^b-é]",
  "[\\W]",
  "[\\c1]",
  "[\\101-\\103]",
  "[\\8]",
  "/",
  "🦎",
];
const q = [
  "",
  "",
  "",
  "",
  "*",
  "+",
  "?",
  "*?",
  "+?",
  "??",
  "{2}",
  "{1,2}",
  "{0,1}?",
  "{2,}",
  "{0}",
];
function re(d) {
  let s = "";
  const n = 1 + rnd(3);
  for (let i = 0; i < n; i++) {
    let a;
    if (d > 0 && rnd(2) == 0) {
      a =
        pick([
          "(",
          "(",
          "(",
          "(?:",
          "(?=",
          "(?!",
          "(?<=",
          "(?<!",
          "(?<n>",
          "(?<m>",
        ]) +
        re(d - 1) +
        ")";
    } else a = pick(atoms);
    s += a + pick(q);
  }
  if (rnd(3) == 0) s += "|" + re(d > 0 ? 1 : 0);
  return s;
}
const chars = [
  "a",
  "a",
  "a",
  "b",
  "b",
  "A",
  "c",
  "é",
  "É",
  "1",
  "2",
  "-",
  "_",
  " ",
  "\n",
  "\r",
  "ſ",
  "K",
  "ß",
  "x",
  "\u0001",
  "\\",
  "{",
  "}",
  "]",
  "🦎",
  "8",
  "\u2028",
];

function randomCases() {
  const cases = [];
  while (cases.length < RANDOM_CASES) {
    const flags = [
      ["g", 3],
      ["i", 3],
      ["m", 4],
      ["y", 12],
      ["s", 5],
    ].map(([flag, rarity]) => (rnd(rarity) ? "" : flag));
    const broken = rnd(40) === 0 ? pick([")", "(", "[", "\\"]) : "";
    const pattern = `/${re(3)}${broken}/${flags.join("")}`;
    const text = Array.from({ length: rnd(9) }, () => pick(chars)).join("");
    const result = found(pattern, text);
    if (result || rnd(100) < KEPT_REFUSALS * 100)
      cases.push({ pattern, text, found: result });
  }
  return cases;
}

const esc = (s) =>
  JSON.stringify(s).replace(
    /[\u007f-\u00a0\u0100-\uffff]/g,
    (c) => "\\u" + c.charCodeAt(0).toString(16).padStart(4, "0"),
  );
const written = L.flatMap((c) =>
  c.texts.map((t) => ({
    name: c.name,
    pattern: c.pattern,
    text: t,
    found: found(c.pattern, t),
  })),
);
const target = path.join(__dirname, "../resources");
fs.writeFileSync(
  path.join(target, "javascript-regex.json"),
  `[${written.map(esc).join(",")}]`,
);
fs.writeFileSync(
  path.join(target, "javascript-regex-random.jsonl"),
  randomCases().map(esc).join("\n") + "\n",
);
