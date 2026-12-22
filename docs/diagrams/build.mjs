#!/usr/bin/env node
import { spawnSync } from "node:child_process";
import { createHash } from "node:crypto";
import { existsSync, mkdirSync, readFileSync, readdirSync, rmSync, statSync, writeFileSync } from "node:fs";
import { tmpdir } from "node:os";
import { basename, dirname, join, relative, resolve } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const repoRoot = resolve(here, "../..");
const srcDir = join(here, "src");
const outDir = join(repoRoot, "client/web/src/jsMain/resources/design");
const sharedDirName = "_shared";

const TYPE_LABELS = {
  architecture: "구성도",
  sequence: "시퀀스",
  lifecycle: "상태 전이",
  dataflow: "데이터 흐름",
  erd: "ERD",
  tree: "구조",
  workflow: "절차",
  class: "클래스",
  timeline: "타임라인",
  waterfall: "소요 시간",
};
const HOIST_MIN_BYTES = 50_000;

function parseArgs(argv) {
  const args = { only: [], check: false };
  for (let i = 0; i < argv.length; i++) {
    const a = argv[i];
    if (a === "--archify") args.archify = argv[++i];
    else if (a === "--work") args.work = argv[++i];
    else if (a === "--only") args.only.push(argv[++i]);
    else if (a === "--index-only") args.indexOnly = true;
    else if (a === "--help" || a === "-h") args.help = true;
    else throw new Error(`모르는 인자: ${a}`);
  }
  return args;
}

function usage() {
  console.log(`쓰는 법: node docs/diagrams/build.mjs --archify <archify.mjs 경로> [--only <slug>]... [--index-only] [--work <폴더>]

  --archify     Archify CLI(bin/archify.mjs)의 경로. 환경 변수 ARCHIFY_CLI 로도 받는다.
  --only        그 그림만 다시 만든다 (여러 번 쓸 수 있다). 목록은 늘 전부 다시 만든다.
  --index-only  그림은 그대로 두고 목록 페이지만 다시 만든다. Archify 가 없어도 된다.
  --work        finalize 의 결과와 영수증을 두는 폴더. 기본은 임시 폴더.`);
}

function walk(dir) {
  return readdirSync(dir).flatMap((name) => {
    const path = join(dir, name);
    return statSync(path).isDirectory() ? walk(path) : [path];
  });
}

function loadDiagrams() {
  const found = walk(srcDir)
    .filter((path) => path.endsWith(".json"))
    .map((path) => {
      const match = /^(.+)\.([a-z]+)\.json$/.exec(basename(path));
      if (!match || !TYPE_LABELS[match[2]]) throw new Error(`파일 이름이 <slug>.<type>.json 이 아니다: ${relative(repoRoot, path)}`);
      const group = relative(srcDir, dirname(path)).split(/[\\/]/)[0];
      if (!group) throw new Error(`그림은 src/<묶음>/ 아래에 둔다: ${relative(repoRoot, path)}`);
      const spec = JSON.parse(readFileSync(path, "utf8"));
      if (spec.diagram_type !== match[2]) throw new Error(`파일 이름의 종류와 diagram_type 이 다르다: ${relative(repoRoot, path)}`);
      if (spec.meta?.output !== `${match[1]}.html`) throw new Error(`meta.output 은 "${match[1]}.html" 이어야 한다: ${relative(repoRoot, path)}`);
      return { path, slug: match[1], type: match[2], group, spec };
    });
  const seen = new Map();
  for (const d of found) {
    if (d.slug === "index") throw new Error(`slug 로 index 는 쓰지 못한다: ${relative(repoRoot, d.path)}`);
    if (seen.has(d.slug)) throw new Error(`slug 가 겹친다: ${d.slug} (${relative(repoRoot, seen.get(d.slug))}, ${relative(repoRoot, d.path)})`);
    seen.set(d.slug, d.path);
  }
  return found;
}

function finalize(diagram, archify, workRoot) {
  const workDir = join(workRoot, diagram.slug);
  rmSync(workDir, { recursive: true, force: true });
  mkdirSync(workDir, { recursive: true });
  const output = join(workDir, `${diagram.slug}.html`);
  const quality = diagram.spec.meta.quality_profile ?? "showcase";
  const result = spawnSync(
    process.execPath,
    [archify, "finalize", diagram.type, diagram.path, output, "--repo-root", repoRoot, "--quality", quality, "--json", "--no-update-notice"],
    { cwd: workDir, encoding: "utf8", maxBuffer: 64 * 1024 * 1024 },
  );
  let receipt = null;
  try {
    receipt = JSON.parse(result.stdout);
  } catch {
    receipt = null;
  }
  if (result.status !== 0 || !receipt || receipt.status !== "pass") {
    console.error(`\n실패: ${diagram.slug} (${diagram.type})`);
    if (receipt) {
      console.error(`  단계: ${receipt.failedStage ?? "?"}  ${JSON.stringify(receipt.gates ?? {})}`);
      for (const d of receipt.diagnostics ?? []) {
        console.error(`  - ${d.code}: ${d.message}`);
        for (const fix of d.supportedFixes ?? []) console.error(`      고치는 길: ${fix}`);
      }
      if (receipt.evidence?.summaryReceipt) console.error(`  영수증: ${receipt.evidence.summaryReceipt}`);
    } else {
      console.error(result.stdout?.slice(0, 2000));
      console.error(result.stderr?.slice(0, 2000));
    }
    return null;
  }
  return output;
}

const THEME_SYNC = `<script>try{if(!localStorage.getItem("archify-theme")){var t=localStorage.getItem("commerce-theme");localStorage.setItem("archify-theme",t==="dark"?"dark":"light")}}catch(e){}</script>`;

function hoistShared(html, shared) {
  const replaceBlock = (source, tag, toRef) =>
    source.replace(new RegExp(`<${tag}>([\\s\\S]*?)</${tag}>`, "g"), (whole, body) => {
      if (Buffer.byteLength(body) < HOIST_MIN_BYTES) return whole;
      const ext = tag === "script" ? "js" : "css";
      const name = `viewer-${createHash("sha256").update(body).digest("hex").slice(0, 12)}.${ext}`;
      shared.set(name, body);
      return toRef(`${sharedDirName}/${name}`);
    });
  let out = replaceBlock(html, "style", (href) => `<link rel="stylesheet" href="${href}">`);
  out = replaceBlock(out, "script", (src) => `<script src="${src}"></script>`);
  if (!out.includes("<head>")) throw new Error("Archify HTML 에 <head> 가 없다");
  return out.replace("<head>", `<head>\n${THEME_SYNC}`);
}

function escapeHtml(text) {
  return String(text).replace(/[&<>"]/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;" })[c]);
}

function collectPaths(node, counts) {
  if (Array.isArray(node)) {
    node.forEach((item) => collectPaths(item, counts));
  } else if (node && typeof node === "object") {
    for (const [key, value] of Object.entries(node)) {
      if ((key === "sources" || key === "citations") && Array.isArray(value)) {
        for (const ref of value) if (ref?.path) counts.set(ref.path, (counts.get(ref.path) ?? 0) + 1);
      } else {
        collectPaths(value, counts);
      }
    }
  }
}

function basisLabel(path) {
  const design = /^docs\/design\/(F\d+)-/.exec(path);
  if (design) return design[1];
  const adr = /^docs\/adr\/(\d{4})-/.exec(path);
  if (adr) return `ADR-${adr[1]}`;
  return basename(path);
}

function basisOf(spec) {
  const counts = new Map();
  collectPaths(spec, counts);
  const byLabel = new Map();
  for (const [path, count] of counts) {
    const label = basisLabel(path);
    const entry = byLabel.get(label) ?? { label, path, count: 0 };
    entry.count += count;
    byLabel.set(label, entry);
  }
  return [...byLabel.values()].sort((a, b) => b.count - a.count || a.label.localeCompare(b.label)).slice(0, 5);
}

function loadGroups(diagrams) {
  const declared = JSON.parse(readFileSync(join(here, "groups.json"), "utf8"));
  const groups = declared.map((g) => ({ ...g, order: g.order ?? [] }));
  for (const d of diagrams) {
    if (!groups.some((g) => g.id === d.group)) groups.push({ id: d.group, title: d.group, description: "", order: [] });
  }
  return groups
    .map((g) => {
      const items = diagrams.filter((d) => d.group === g.id);
      const rank = (d) => {
        const i = g.order.indexOf(d.slug);
        return i < 0 ? g.order.length : i;
      };
      items.sort((a, b) => rank(a) - rank(b) || a.slug.localeCompare(b.slug));
      return { ...g, items };
    })
    .filter((g) => g.items.length > 0);
}

function renderIndex(groups, total) {
  const card = (d) => {
    const repo = d.spec.meta.repository;
    const chips = basisOf(d.spec)
      .map((b) => {
        const text = escapeHtml(b.label);
        if (!repo) return `<li class="design-basis-item">${text}</li>`;
        const href = `${repo.url.replace(/\/$/, "")}/blob/${repo.revision}/${b.path}`;
        return `<li class="design-basis-item"><a href="${escapeHtml(href)}" rel="noopener">${text}</a></li>`;
      })
      .join("");
    return `        <li class="design-card">
          <a class="design-card-link" href="${escapeHtml(d.slug)}.html">
            <span class="ds-badge ds-badge-brand">${escapeHtml(TYPE_LABELS[d.type])}</span>
            <span class="design-card-title">${escapeHtml(d.spec.meta.title)}</span>
          </a>
          <p class="design-card-desc">${escapeHtml(d.spec.meta.subtitle ?? "")}</p>
          ${chips ? `<ul class="design-basis" aria-label="근거 문서">${chips}</ul>` : ""}
        </li>`;
  };
  const section = (g) => `    <section class="design-group" aria-labelledby="group-${escapeHtml(g.id)}">
      <div class="design-group-head">
        <h2 id="group-${escapeHtml(g.id)}">${escapeHtml(g.title)}</h2>
        ${g.description ? `<p>${escapeHtml(g.description)}</p>` : ""}
      </div>
      <ul class="design-grid">
${g.items.map(card).join("\n")}
      </ul>
    </section>`;
  const nav = groups.map((g) => `<a href="#group-${escapeHtml(g.id)}">${escapeHtml(g.title)} <span>${g.items.length}</span></a>`).join("");
  return `<!doctype html>
<html lang="ko" data-theme="light">
  <head>
    <meta charset="UTF-8" />
    <meta name="viewport" content="width=device-width, initial-scale=1.0" />
    <title>설계 그림 · Takt</title>
    <meta name="description" content="commerce-server 의 설계를 그린 그림 모음입니다." />
    <link rel="icon" href="data:," />
    <link rel="stylesheet" href="/fonts/pretendard.css" />
    <link rel="stylesheet" href="/ds/tokens.css" />
    <link rel="stylesheet" href="/ds/components.css" />
    <link rel="stylesheet" href="/ds/icons/icons.css" />
    <link rel="stylesheet" href="index.css" />
    <script>try{var t=localStorage.getItem("commerce-theme");if(t==="light"||t==="dark")document.documentElement.setAttribute("data-theme",t)}catch(e){}</script>
  </head>
  <body>
    <a class="design-skip" href="#main">본문으로 건너뛰기</a>
    <header class="design-top">
      <div class="design-top-inner">
        <a class="design-brand" href="/">
          <svg class="ds-icon" aria-hidden="true" focusable="false"><use href="/ds/icons/sprite.svg#ds-cpu"></use></svg>
          <span>Takt</span>
        </a>
        <span class="design-top-title">설계 그림</span>
        <a class="ds-button ds-button-secondary ds-button-sm design-back" href="/">
          <svg class="ds-icon" aria-hidden="true" focusable="false"><use href="/ds/icons/sprite.svg#ds-arrow-left"></use></svg>
          <span>콘솔로 돌아가기</span>
        </a>
      </div>
    </header>
    <main id="main" class="design-main">
      <div class="design-intro">
        <h1>설계 그림</h1>
        <p>commerce-server 의 설계 문서(F001 · F002 · ADR)와 배포 · 설정 파일을 그린 그림 ${total}장입니다. 정본은 문서이고, 그림은 그것을 읽기 쉽게 옮긴 것입니다. 그림의 마디와 선을 누르면 근거가 된 문서의 자리가 나옵니다.</p>
        <nav class="design-jump" aria-label="묶음으로 가기">${nav}</nav>
      </div>
${groups.map(section).join("\n")}
    </main>
  </body>
</html>
`;
}

function main() {
  const args = parseArgs(process.argv.slice(2));
  if (args.help) return usage();
  const diagrams = loadDiagrams();
  for (const slug of args.only) if (!diagrams.some((d) => d.slug === slug)) throw new Error(`없는 그림: ${slug}`);
  mkdirSync(join(outDir, sharedDirName), { recursive: true });

  if (!args.indexOnly) {
    const archify = args.archify ?? process.env.ARCHIFY_CLI;
    if (!archify || !existsSync(archify)) {
      usage();
      throw new Error("Archify CLI 를 찾지 못했다. --archify 나 ARCHIFY_CLI 로 bin/archify.mjs 의 경로를 준다.");
    }
    const workDir = resolve(args.work ?? join(tmpdir(), "commerce-diagrams"));
    mkdirSync(workDir, { recursive: true });
    const targets = args.only.length ? diagrams.filter((d) => args.only.includes(d.slug)) : diagrams;
    const failed = [];
    for (const d of targets) {
      process.stdout.write(`finalize ${d.slug} (${d.type}) … `);
      const produced = finalize(d, resolve(archify), workDir);
      if (!produced) {
        failed.push(d.slug);
        continue;
      }
      const shared = new Map();
      const html = hoistShared(readFileSync(produced, "utf8"), shared);
      for (const [name, body] of shared) writeFileSync(join(outDir, sharedDirName, name), body);
      writeFileSync(join(outDir, `${d.slug}.html`), html);
      console.log(`${(Buffer.byteLength(html) / 1024).toFixed(0)} KiB`);
    }
    if (failed.length) {
      console.error(`\n통과하지 못한 그림 ${failed.length}장: ${failed.join(", ")}. 목록은 고치지 않았다.`);
      process.exit(1);
    }
  }

  const missing = diagrams.filter((d) => !existsSync(join(outDir, `${d.slug}.html`)));
  if (missing.length) throw new Error(`결과물이 없는 그림: ${missing.map((d) => d.slug).join(", ")}. --only 없이 다시 돌린다.`);

  const keep = new Set([...diagrams.map((d) => `${d.slug}.html`), "index.html", "index.css", sharedDirName]);
  for (const name of readdirSync(outDir)) if (!keep.has(name)) rmSync(join(outDir, name), { recursive: true });
  const used = new Set();
  for (const d of diagrams) {
    const html = readFileSync(join(outDir, `${d.slug}.html`), "utf8");
    for (const m of html.matchAll(new RegExp(`${sharedDirName}/(viewer-[0-9a-f]+\\.(?:js|css))`, "g"))) used.add(m[1]);
  }
  for (const name of readdirSync(join(outDir, sharedDirName))) if (!used.has(name)) rmSync(join(outDir, sharedDirName, name));

  const groups = loadGroups(diagrams);
  writeFileSync(join(outDir, "index.html"), renderIndex(groups, diagrams.length));
  writeFileSync(join(outDir, "index.css"), readFileSync(join(here, "index.css"), "utf8"));
  console.log(`목록: 묶음 ${groups.length}개, 그림 ${diagrams.length}장 → ${relative(repoRoot, outDir)}`);
}

try {
  main();
} catch (error) {
  console.error(error.message);
  process.exit(1);
}
