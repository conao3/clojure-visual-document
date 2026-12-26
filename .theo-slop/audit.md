# Stage 1 audit

Stage 1 review only. All src, dev, resources/public and test files, build configuration and CI. Generated assets and YAML are data.

All 11 Clojure and two Node tests contain checks that can fail. No fixed sleeps or proven dead public APIs. Public adapters require compatibility review. No deletions proposed without independent verification.

## 1. Conditional test gap

`test/visual_document/core_test.clj:69-85`

Both metadata loops perform zero assertions for an empty document map. Check that documents is nonempty before iteration. The handler test separately requires specific production pages.

## 2. Duplicate parsing

`test/visual_document/core_test.clj:73,81`

The two loops parse the same 679 YAML strings twice. Share parsed entries while retaining both assertion groups and path diagnostics.

## 3. Repeated site construction

`test/visual_document/core_test.clj:62,88,96,150`

Four read-only tests each build the entire site. Check fixture isolation before sharing one immutable site per run. The export failure test needs its own stub.

## 4. Forwarding wrapper

`src/visual_document/pages/sitemap.clj:6-7`

path->href only delegates to routes/path->href. The sitemap calls routes/page-path->href directly. Check external callers before changing this public var.

## 5. Unused public adapter

`src/visual_document/pages/ns.clj:66-69`

pages maps page into a path dictionary. No in-tree caller uses pages. The site consumes document directly and tests still exercise page. External use is unknown.

## 6. Duplicate suffix handling

`src/visual_document/pages/ns.clj:27,49`

document and var-path both strip the same terminal .yml from the same source path. Pass the stripped title into the private helper and retain dot escaping.

## 7. Route collision

`src/visual_document/pages/ns.clj:26-32 and src/visual_document/core.clj:45`

Calling document with /a/...yml and /a/[dot-dot].yml yields /ns/a/[dot-dot]/index.html for both. The path map silently keeps one document while the catalog lists both. Reject duplicate paths before export. The current 679 inputs export to 679 distinct pages.

## 8. Published placeholder

`src/visual_document/pages/function_notation.clj:5-7`

The sitemap links to /function-notation/ whose entire page body is a hello heading. Confirm the intended notation content before changing this route.

## 9. Redundant docstring

`src/visual_document/core.clj:70-73`

The docstring repeats the role of -main without explaining that it only logs arguments. The server and export each have separate entry points.

## 10. Repeated rendering

`src/visual_document/core.clj:38-49,62-63`

Stasis invokes site on each normal request including CSS and JavaScript. See 10wh.md for measured impact and cache constraints.
