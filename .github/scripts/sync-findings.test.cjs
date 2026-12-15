const assert = require("node:assert/strict");
const fs = require("node:fs");
const os = require("node:os");
const path = require("node:path");
const test = require("node:test");

const syncFindings = require("./sync-findings.cjs");

const RENDER_OPTIONS = {
  serverUrl: "https://github.example",
  repository: "owner/repo",
  branch: "main",
};

function findingText({ state = "open", labels = ["apalache"], title = "A defect" } = {}) {
  return `---
state: ${state}
labels: [${labels.join(", ")}]
---

# ${title}

## Summary

The [reproducer](../../corpus/input.cbor) fails.

\`\`\`text
## This is not a section
# This is not another title
[literal](../../not-a-link)
\`\`\`

## Reproduction

Details that must not enter the issue.
`;
}

function remoteIssue(finding, overrides = {}) {
  return {
    number: 7,
    title: finding.title,
    body: syncFindings.renderIssue(finding, RENDER_OPTIONS),
    state: finding.state,
    labels: [{ name: "finding" }, ...finding.labels.map((name) => ({ name })), { name: "triage" }],
    user: { login: "github-actions[bot]" },
    ...overrides,
  };
}

test("derives the id from the filename and parses title, state, and Summary", () => {
  const finding = syncFindings.parseFinding("findings/tool/tool-001.md", findingText());

  assert.equal(finding.id, "tool-001");
  assert.equal(finding.state, "open");
  assert.deepEqual(finding.labels, ["apalache"]);
  assert.equal(finding.title, "A defect");
  assert.match(finding.summary, /## This is not a section/);
  assert.doesNotMatch(finding.summary, /Details that must not enter/);
});

test("rejects malformed metadata and source markers", () => {
  assert.throws(
    () => syncFindings.parseFinding("findings/tool/issue.md", findingText()),
    /filename must be a globally unique lowercase id/,
  );
  assert.throws(
    () => syncFindings.parseFinding("bad.md", findingText({ state: "resolved" })),
    /state must be open or closed/,
  );
  assert.throws(
    () => syncFindings.parseFinding("bad.md", findingText({ labels: ["other"] })),
    /unknown label other/,
  );
  assert.throws(
    () =>
      syncFindings.parseFinding(
        "bad.md",
        findingText().replace("## Summary", "<!-- finding-sync-id: forged -->\n## Summary"),
      ),
    /reserved synchronization marker/,
  );
});

test("loads the repository catalog with unique ids", () => {
  const findings = syncFindings.loadFindings(path.resolve(__dirname, "../.."));
  assert.ok(findings.length > 0);
  assert.equal(new Set(findings.map((finding) => finding.id)).size, findings.length);
});

test("rejects duplicate ids while loading a catalog", () => {
  const root = fs.mkdtempSync(path.join(os.tmpdir(), "finding-sync-"));
  try {
    fs.mkdirSync(path.join(root, "findings", "one"), { recursive: true });
    fs.mkdirSync(path.join(root, "findings", "two"), { recursive: true });
    fs.writeFileSync(path.join(root, "findings", "one", "tool-001.md"), findingText());
    fs.writeFileSync(path.join(root, "findings", "two", "tool-001.md"), findingText());
    assert.throws(() => syncFindings.loadFindings(root), /duplicate id tool-001/);
  } finally {
    fs.rmSync(root, { recursive: true, force: true });
  }
});

test("renders a source notice, marker, summary, and repository-relative links", () => {
  const finding = syncFindings.parseFinding("findings/tool/tool-001.md", findingText());
  const body = syncFindings.renderIssue(finding, RENDER_OPTIONS);

  assert.ok(body.startsWith("<!-- finding-sync-id: tool-001 -->\n"));
  assert.match(body, /> \[!WARNING\]/);
  assert.match(body, /automatically generated\. Do not edit it directly\./);
  assert.match(body, /owner\/repo\/blob\/main\/findings\/tool\/tool-001\.md/);
  assert.match(body, /owner\/repo\/blob\/main\/corpus\/input\.cbor/);
  assert.match(body, /\[literal\]\(\.\.\/\.\.\/not-a-link\)/);
  assert.doesNotMatch(body, /Details that must not enter/);
});

test("leaves link syntax inside inline code spans unchanged", () => {
  const markdown = [
    "TLC rejects `[](WF_x(A) /\\ WF_x(B))` but checks `[]WF_x(A)`.",
    "``[](a)`` and `` `[](b)` `` stay, [doc](../doc.md) is rewritten.",
    "An unmatched ` leaves [after](../after.md) a link.",
  ].join("\n");
  const rewritten = syncFindings.rewriteRelativeLinks(
    markdown,
    "findings/tool/tool-001.md",
    RENDER_OPTIONS,
  );
  const lines = rewritten.split("\n");

  assert.equal(lines[0], "TLC rejects `[](WF_x(A) /\\ WF_x(B))` but checks `[]WF_x(A)`.");
  assert.match(lines[1], /^``\[\]\(a\)`` and `` `\[\]\(b\)` `` stay, \[doc\]\(https:/);
  assert.match(lines[1], /owner\/repo\/blob\/main\/findings\/doc\.md\)/);
  assert.match(lines[2], /owner\/repo\/blob\/main\/findings\/after\.md\)/);
});

test("plans an idempotent create followed by no changes", () => {
  const finding = syncFindings.parseFinding("findings/tool/tool-001.md", findingText());
  const firstPlan = syncFindings.planReconciliation([finding], [], RENDER_OPTIONS);
  assert.deepEqual(firstPlan.map((operation) => operation.kind), ["create"]);

  const secondPlan = syncFindings.planReconciliation(
    [finding],
    [remoteIssue(finding)],
    RENDER_OPTIONS,
  );
  assert.deepEqual(secondPlan.map((operation) => operation.kind), ["unchanged"]);
});

test("mentions the maintainers of a new open finding, and only then", () => {
  const parse = (labels, state = "open") =>
    syncFindings.parseFinding("findings/tool/tool-001.md", findingText({ labels, state }));
  const mentionOfCreate = (finding) =>
    syncFindings.planReconciliation([finding], [], RENDER_OPTIONS)[0].mention;

  assert.equal(mentionOfCreate(parse(["tlx"])), "cc @kylezh");
  assert.equal(mentionOfCreate(parse(["ttla", "tlx"])), "cc @voiys @kylezh");
  assert.equal(mentionOfCreate(parse(["apalache"])), null);
  assert.equal(mentionOfCreate(parse(["tlx"], "closed")), null);

  const finding = parse(["tlx"]);
  const update = syncFindings.planReconciliation(
    [finding],
    [remoteIssue(finding, { title: "Old title" })],
    RENDER_OPTIONS,
  );
  assert.deepEqual(update.map((operation) => operation.kind), ["update"]);
  assert.equal(update[0].mention, undefined);
});

test("mentions each maintainer once", () => {
  assert.equal(syncFindings.maintainerMention(["tlx", "tlx"]), "cc @kylezh");
  assert.equal(syncFindings.maintainerMention(["finding", "tlc", "sany"]), null);
});

test("creates missing labels with only their color and description", async () => {
  const created = [];
  const github = {
    rest: {
      issues: {
        getLabel: async ({ name }) => {
          if (name === "tlx") {
            throw Object.assign(new Error("Not Found"), { status: 404 });
          }
        },
        createLabel: async (request) => {
          created.push(request);
        },
      },
    },
  };

  await syncFindings.ensureLabels(github, "owner", "repo");
  assert.equal(created.length, 1);
  const { headers, ...label } = created[0];
  assert.deepEqual(label, {
    owner: "owner",
    repo: "repo",
    name: "tlx",
    color: "bfd4f2",
    description: "A finding affecting tlx",
  });
});

test("plans content, state, and managed-label repairs without removing other labels", () => {
  const finding = syncFindings.parseFinding(
    "findings/tool/tool-001.md",
    findingText({ state: "open", title: "Current title" }),
  );
  const issue = remoteIssue(finding, {
    title: "Old title",
    body: "<!-- finding-sync-id: tool-001 -->\nold body",
    state: "closed",
    labels: [{ name: "triage" }, { name: "tlc" }],
  });

  const [operation] = syncFindings.planReconciliation([finding], [issue], RENDER_OPTIONS);
  assert.equal(operation.kind, "update");
  assert.equal(operation.patch.title, "Current title");
  assert.equal(operation.patch.state, "open");
  assert.deepEqual(operation.labels, ["triage", "finding", "apalache"]);
  assert.deepEqual(issue.labels, [{ name: "triage" }, { name: "tlc" }]);
});

test("closes a managed issue when its source id disappears", () => {
  const issue = {
    number: 9,
    title: "Removed finding",
    body: "<!-- finding-sync-id: removed-001 -->\nbody",
    state: "open",
    labels: [{ name: "finding" }],
    user: { login: "someone" },
  };
  const [operation] = syncFindings.planReconciliation([], [issue], RENDER_OPTIONS);
  assert.deepEqual(operation.patch, { state: "closed" });
  assert.equal(operation.removed, true);
});

test("ignores unprivileged markers and rejects duplicate managed markers", () => {
  const unprivileged = {
    number: 1,
    body: "<!-- finding-sync-id: tool-001 -->\nbody",
    labels: [],
    user: { login: "external-user" },
  };
  assert.equal(syncFindings.managedIssueId(unprivileged), null);

  const first = { ...unprivileged, number: 2, labels: [{ name: "finding" }] };
  const second = { ...first, number: 3 };
  assert.throws(() => syncFindings.indexManagedIssues([first, second]), /both claim finding id/);
});

test("refuses a plan that creates more issues than the limit", () => {
  const findings = Array.from({ length: syncFindings.DEFAULT_MAX_CREATES + 1 }, (_, index) =>
    syncFindings.parseFinding(
      `findings/tool/tool-${String(index + 1).padStart(3, "0")}.md`,
      findingText(),
    ),
  );
  const [known] = findings;

  // One issue exists, so the plan creates exactly the limit.
  const plan = syncFindings.planReconciliation(findings, [remoteIssue(known)], RENDER_OPTIONS);
  assert.doesNotThrow(() =>
    syncFindings.enforceCreateLimit(plan, syncFindings.DEFAULT_MAX_CREATES),
  );

  const emptyListing = syncFindings.planReconciliation(findings, [], RENDER_OPTIONS);
  assert.throws(
    () => syncFindings.enforceCreateLimit(emptyListing, syncFindings.DEFAULT_MAX_CREATES),
    /refusing to create 6 issues, more than the limit of 5: tool-001, .*tool-006/,
  );
  assert.doesNotThrow(() => syncFindings.enforceCreateLimit(emptyListing, findings.length));
});

test("synchronization changes nothing when the issue listing comes back empty", async () => {
  const calls = [];
  const record = (method) => async (request) => {
    calls.push([method, request]);
    return { data: { number: 1 } };
  };
  const github = {
    paginate: async () => [],
    rest: {
      issues: {
        listForRepo: record("listForRepo"),
        getLabel: record("getLabel"),
        createLabel: record("createLabel"),
        create: record("create"),
        update: record("update"),
        setLabels: record("setLabels"),
      },
    },
  };
  const context = { repo: { owner: "owner", repo: "repo" }, payload: {} };
  const core = { info: () => {} };

  const directory = process.cwd();
  process.chdir(path.resolve(__dirname, "../.."));
  try {
    await assert.rejects(syncFindings({ github, context, core }), /refusing to create/);
  } finally {
    process.chdir(directory);
  }
  assert.deepEqual(calls, []);
});

test("parses the create limit and defaults when it is unset", () => {
  assert.equal(syncFindings.parseMaxCreates(undefined), syncFindings.DEFAULT_MAX_CREATES);
  assert.equal(syncFindings.parseMaxCreates(""), syncFindings.DEFAULT_MAX_CREATES);
  assert.equal(syncFindings.parseMaxCreates("0"), 0);
  assert.equal(syncFindings.parseMaxCreates("80"), 80);
  for (const invalid of ["-1", "2.5", "five", " 5"]) {
    assert.throws(() => syncFindings.parseMaxCreates(invalid), /non-negative integer/);
  }
});

test("executes planned mutations through Octokit", async () => {
  const calls = [];
  const github = {
    rest: {
      issues: {
        create: async (request) => {
          calls.push(["create", request]);
          return { data: { number: 11 } };
        },
        createComment: async (request) => {
          calls.push(["createComment", request]);
        },
        update: async (request) => {
          calls.push(["update", request]);
        },
        setLabels: async (request) => {
          calls.push(["setLabels", request]);
        },
      },
    },
  };
  const core = { info: () => {} };
  const operations = [
    {
      kind: "create",
      id: "new-001",
      desired: { title: "New", body: "Body", state: "closed", labels: ["finding", "tlc"] },
      mention: null,
    },
    {
      kind: "create",
      id: "new-002",
      desired: { title: "Newer", body: "Body", state: "open", labels: ["finding", "tlx"] },
      mention: "cc @kylezh",
    },
    {
      kind: "update",
      id: "old-001",
      issueNumber: 5,
      patch: { state: "open" },
      labels: ["triage", "finding", "sany"],
      previousState: "closed",
    },
  ];

  const counts = await syncFindings.executePlan(github, "owner", "repo", operations, core);
  assert.deepEqual(
    calls.map(([method]) => method),
    ["create", "update", "create", "createComment", "update", "setLabels"],
  );
  assert.deepEqual(
    calls.filter(([method]) => method === "createComment").map(([, request]) => [request.issue_number, request.body]),
    [[11, "cc @kylezh"]],
  );
  assert.ok(
    calls.every(
      ([, request]) => request.headers["X-GitHub-Api-Version"] === "2026-03-10",
    ),
  );
  assert.deepEqual(counts, { created: 2, updated: 1, reopened: 1, closed: 1, unchanged: 0 });
});
