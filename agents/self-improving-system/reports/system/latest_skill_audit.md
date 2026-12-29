# Skill Environment Audit Report

**Generated:** 2026-12-29 13:22:06
**Total SKILL.md:** 135 | **Unique Names:** 125 | **User:** 3 | **Plugin:** 111 | **Built-in:** 21
**Missing Frontmatter/Name/Desc:** 0/0/0 | **User Broken Refs:** 0 | **>500 Lines:** 5
**No Error-Handling Keyword:** 46 | **No Verification Keyword:** 10 | **No Reporting Keyword:** 100

## Duplicate Skill Names

- `credentials` (x3): plugin_skill:chemistry/credentials[60859C972AC5], plugin_skill:genomics/credentials[60859C972AC5], plugin_skill:scientific-literature/credentials[60859C972AC5]
- `literature-search-openalex` (x2): plugin_skill:chemistry/literature_search_openalex[A5F14431DA02], plugin_skill:scientific-literature/literature_search_openalex[A5F14431DA02]
- `pubmed-database` (x2): plugin_skill:chemistry/pubmed_database[099F971D7F28], plugin_skill:scientific-literature/pubmed_database[099F971D7F28]
- `uv` (x3): plugin_skill:chemistry/uv[27A793AEC96E], plugin_skill:genomics/uv[27A793AEC96E], plugin_skill:scientific-literature/uv[27A793AEC96E]
- `workflow-skill-creator` (x3): plugin_skill:chemistry/workflow_skill_creator[2FD34C7F0FC8], plugin_skill:genomics/workflow_skill_creator[2FD34C7F0FC8], plugin_skill:scientific-literature/workflow_skill_creator[2FD34C7F0FC8]
- `swarm` (x3): builtin_skill:/native_swarm[7D958EC8AEA2], builtin_skill:/native_swarm_coordination[6F9391FD6FBB], builtin_skill:/native_swarm_sizing[EE665E3EEB4A]

## All Discovered Skills

| Kind | Plugin | Name | Version | Lines | Err | Ver | Rep | BrokenRefs |
| :--- | :--- | :--- | :--- | ---: | :---: | :---: | :---: | ---: |
| builtin_skill | - | `agy-customizations` | - | 110 | N | N | N | 0 |
| builtin_skill | - | `antigravity-guide` | - | 161 | Y | Y | Y | 0 |
| builtin_skill | - | `automation` | - | 590 | Y | Y | Y | 0 |
| builtin_skill | - | `conversations` | - | 195 | Y | Y | N | 0 |
| builtin_skill | - | `document_deliverables` | - | 14 | N | Y | N | 0 |
| builtin_skill | - | `generative_ui` | - | 156 | Y | N | N | 0 |
| builtin_skill | - | `mcp-app-development` | - | 296 | Y | Y | N | 0 |
| builtin_skill | - | `memory` | - | 13 | N | N | N | 0 |
| builtin_skill | - | `migrate-agent-settings` | - | 198 | N | Y | Y | 0 |
| builtin_skill | - | `migrate-workflows` | - | 133 | N | Y | N | 0 |
| builtin_skill | - | `permissioned-github` | - | 188 | Y | N | Y | 0 |
| builtin_skill | - | `plugin` | - | 392 | Y | Y | N | 0 |
| builtin_skill | - | `run-workflow` | - | 259 | Y | Y | N | 0 |
| builtin_skill | - | `swarm` | - | 382 | Y | Y | Y | 0 |
| builtin_skill | - | `swarm` | - | 378 | Y | Y | Y | 0 |
| builtin_skill | - | `swarm` | - | 381 | Y | Y | Y | 0 |
| builtin_skill | - | `swarm_monitor` | - | 118 | Y | Y | N | 0 |
| builtin_skill | - | `swarm_narrator` | - | 230 | Y | Y | Y | 0 |
| builtin_skill | - | `swarm_pane` | - | 53 | N | Y | N | 0 |
| builtin_skill | - | `theme` | - | 152 | Y | Y | N | 0 |
| builtin_skill | - | `ui-plugin-navigation` | - | 86 | N | N | N | 0 |
| plugin_skill | android-cli-plugin | `android-cli` | - | 496 | Y | Y | N | 0 |
| plugin_skill | android-cli-plugin | `android-device-hub` | - | 130 | Y | Y | N | 0 |
| plugin_skill | android-cli-plugin | `compose-preview` | - | 167 | Y | Y | Y | 0 |
| plugin_skill | chemistry | `chembl-database` | - | 181 | N | Y | N | 0 |
| plugin_skill | chemistry | `cheminformatics-cofolding` | - | 146 | N | Y | Y | 0 |
| plugin_skill | chemistry | `cheminformatics-core` | - | 236 | Y | Y | Y | 0 |
| plugin_skill | chemistry | `cheminformatics-doc2mol` | - | 187 | N | Y | N | 0 |
| plugin_skill | chemistry | `cheminformatics-ml` | - | 239 | N | Y | N | 0 |
| plugin_skill | chemistry | `cheminformatics-physics` | - | 147 | N | Y | N | 0 |
| plugin_skill | chemistry | `cheminformatics-reactions` | - | 237 | Y | Y | Y | 0 |
| plugin_skill | chemistry | `credentials` | - | 117 | Y | Y | N | 0 |
| plugin_skill | chemistry | `literature-search-openalex` | - | 184 | Y | Y | Y | 0 |
| plugin_skill | chemistry | `pubchem-database` | - | 114 | Y | Y | N | 0 |
| plugin_skill | chemistry | `pubmed-database` | - | 131 | Y | Y | Y | 0 |
| plugin_skill | chemistry | `rdkit-general` | - | 233 | Y | Y | Y | 0 |
| plugin_skill | chemistry | `uv` | - | 52 | N | Y | N | 0 |
| plugin_skill | chemistry | `workflow-skill-creator` | - | 291 | Y | Y | N | 0 |
| plugin_skill | chrome-devtools-plugin | `a11y-debugging` | - | 87 | Y | Y | Y | 0 |
| plugin_skill | chrome-devtools-plugin | `chrome-devtools` | - | 77 | Y | Y | N | 0 |
| plugin_skill | chrome-devtools-plugin | `cookie-debugging` | - | 153 | Y | Y | Y | 0 |
| plugin_skill | chrome-devtools-plugin | `debug-optimize-lcp` | - | 122 | N | Y | N | 0 |
| plugin_skill | chrome-devtools-plugin | `inspect-in-devtools` | - | 188 | Y | Y | Y | 0 |
| plugin_skill | chrome-devtools-plugin | `memory-leak-debugging` | - | 59 | N | Y | N | 0 |
| plugin_skill | chrome-devtools-plugin | `troubleshooting` | - | 99 | Y | Y | N | 0 |
| plugin_skill | firebase | `extension-to-functions-codebase` | - | 130 | N | Y | N | 0 |
| plugin_skill | firebase | `firebase-ai-logic-basics` | 1.0.1 | 205 | N | Y | N | 0 |
| plugin_skill | firebase | `firebase-app-hosting-basics` | - | 78 | N | Y | N | 0 |
| plugin_skill | firebase | `firebase-auth-basics` | - | 126 | N | Y | N | 0 |
| plugin_skill | firebase | `firebase-basics` | - | 149 | Y | Y | N | 0 |
| plugin_skill | firebase | `firebase-crashlytics` | - | 45 | N | N | Y | 0 |
| plugin_skill | firebase | `firebase-data-connect` | - | 195 | N | Y | N | 0 |
| plugin_skill | firebase | `firebase-firestore` | - | 99 | N | N | N | 0 |
| plugin_skill | firebase | `firebase-hosting-basics` | - | 68 | N | Y | N | 0 |
| plugin_skill | firebase | `firebase-remote-config-basics` | - | 124 | Y | Y | N | 0 |
| plugin_skill | firebase | `firebase-security-rules-auditor` | - | 85 | N | Y | N | 0 |
| plugin_skill | firebase | `firestore-rules-creation` | - | 589 | Y | Y | N | 0 |
| plugin_skill | firebase | `xcode-project-setup` | - | 143 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-add-unit-test` | - | 123 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-build-cli-app` | - | 250 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-collect-coverage` | - | 142 | N | Y | Y | 0 |
| plugin_skill | flutter | `dart-fix-runtime-errors` | - | 167 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-generate-test-mocks` | - | 156 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-migrate-to-checks-package` | - | 529 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-resolve-package-conflicts` | - | 117 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-run-static-analysis` | - | 105 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-setup-ffi-assets` | - | 420 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-use-doc-examples` | - | 97 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-use-ffigen` | - | 219 | N | Y | Y | 0 |
| plugin_skill | flutter | `dart-use-path-package` | - | 208 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-use-pattern-matching` | - | 273 | Y | Y | N | 0 |
| plugin_skill | flutter | `dart-use-primary-constructors` | - | 263 | Y | N | N | 0 |
| plugin_skill | flutter | `dart-write-documentation` | - | 137 | N | Y | N | 0 |
| plugin_skill | flutter | `flutter-add-integration-test` | - | 164 | Y | Y | N | 0 |
| plugin_skill | flutter | `flutter-add-widget-preview` | - | 193 | N | N | N | 0 |
| plugin_skill | flutter | `flutter-add-widget-test` | - | 155 | Y | Y | N | 0 |
| plugin_skill | flutter | `flutter-apply-architecture-best-practices` | - | 163 | Y | Y | N | 0 |
| plugin_skill | flutter | `flutter-build-responsive-layout` | - | 140 | Y | Y | N | 0 |
| plugin_skill | flutter | `flutter-fix-layout-issues` | - | 131 | Y | Y | N | 0 |
| plugin_skill | flutter | `flutter-implement-json-serialization` | - | 154 | Y | Y | N | 0 |
| plugin_skill | flutter | `flutter-setup-declarative-routing` | - | 256 | N | Y | N | 0 |
| plugin_skill | flutter | `flutter-setup-localization` | - | 211 | N | Y | N | 0 |
| plugin_skill | flutter | `flutter-use-http-package` | - | 175 | Y | Y | N | 0 |
| plugin_skill | gdrive | `gdrive` | - | 252 | Y | Y | Y | 0 |
| plugin_skill | gemini-api | `gemini-api-cli` | - | 176 | Y | Y | Y | 0 |
| plugin_skill | gemini-api | `gemini-api-dev` | - | 799 | Y | Y | N | 0 |
| plugin_skill | gemini-api | `gemini-embeddings-rag` | - | 108 | Y | Y | N | 0 |
| plugin_skill | gemini-api | `gemini-live-api-dev` | - | 486 | Y | Y | N | 0 |
| plugin_skill | gemini-api | `gemini-omni-flash-api` | - | 413 | Y | Y | Y | 0 |
| plugin_skill | gemini-api | `genie-4-live-world` | - | 441 | Y | Y | N | 0 |
| plugin_skill | genomics | `alphagenome-atlas-website-links` | - | 285 | Y | Y | N | 0 |
| plugin_skill | genomics | `alphagenome-model` | - | 214 | N | Y | Y | 0 |
| plugin_skill | genomics | `alphagenome-variant-impact-score` | - | 379 | N | Y | N | 0 |
| plugin_skill | genomics | `clinvar-database` | - | 374 | Y | Y | N | 0 |
| plugin_skill | genomics | `credentials` | - | 117 | Y | Y | N | 0 |
| plugin_skill | genomics | `dbsnp-database` | - | 353 | Y | Y | N | 0 |
| plugin_skill | genomics | `embl-ebi-ols` | - | 285 | N | Y | N | 0 |
| plugin_skill | genomics | `encode-ccres-database` | - | 202 | Y | Y | N | 0 |
| plugin_skill | genomics | `ensembl-database` | - | 210 | Y | Y | N | 0 |
| plugin_skill | genomics | `gnomad-database` | - | 76 | N | Y | N | 0 |
| plugin_skill | genomics | `gtex-database` | - | 206 | Y | Y | Y | 0 |
| plugin_skill | genomics | `jaspar-database` | - | 128 | N | Y | N | 0 |
| plugin_skill | genomics | `opentargets-database` | - | 205 | Y | Y | N | 0 |
| plugin_skill | genomics | `quickgo-database` | - | 127 | N | Y | N | 0 |
| plugin_skill | genomics | `ucsc-conservation-and-tfbs` | - | 187 | Y | Y | N | 0 |
| plugin_skill | genomics | `unibind-database` | - | 143 | N | Y | N | 0 |
| plugin_skill | genomics | `uv` | - | 52 | N | Y | N | 0 |
| plugin_skill | genomics | `workflow-skill-creator` | - | 291 | Y | Y | N | 0 |
| plugin_skill | google_maps_platform | `google-maps-platform` | 1.0.1 | 455 | Y | Y | N | 0 |
| plugin_skill | google-antigravity-sdk | `google-antigravity-sdk` | - | 144 | Y | Y | N | 0 |
| plugin_skill | modern-web-guidance-plugin | `chrome-extensions` | - | 531 | Y | Y | N | 0 |
| plugin_skill | modern-web-guidance-plugin | `modern-web-guidance` | - | 84 | Y | Y | Y | 0 |
| plugin_skill | science-overview | `science-overview` | - | 49 | N | Y | N | 0 |
| plugin_skill | scientific-literature | `citation-checker` | - | 307 | Y | Y | Y | 0 |
| plugin_skill | scientific-literature | `citation-check-viewer` | - | 209 | N | Y | N | 0 |
| plugin_skill | scientific-literature | `clinical-trials-database` | - | 381 | N | Y | N | 0 |
| plugin_skill | scientific-literature | `credentials` | - | 117 | Y | Y | N | 0 |
| plugin_skill | scientific-literature | `curated-dataset-viewer` | - | 266 | Y | Y | N | 0 |
| plugin_skill | scientific-literature | `dataset-curator` | - | 455 | Y | Y | Y | 0 |
| plugin_skill | scientific-literature | `literature-search-arxiv` | - | 124 | N | Y | N | 0 |
| plugin_skill | scientific-literature | `literature-search-biorxiv` | - | 172 | Y | Y | N | 0 |
| plugin_skill | scientific-literature | `literature-search-europepmc` | - | 232 | Y | Y | N | 0 |
| plugin_skill | scientific-literature | `literature-search-openalex` | - | 184 | Y | Y | Y | 0 |
| plugin_skill | scientific-literature | `map-ncbi-taxonomy` | - | 45 | N | Y | N | 0 |
| plugin_skill | scientific-literature | `map-uberon` | - | 49 | N | Y | N | 0 |
| plugin_skill | scientific-literature | `openfda-database` | - | 249 | Y | Y | N | 0 |
| plugin_skill | scientific-literature | `paper-finder` | - | 152 | Y | Y | Y | 0 |
| plugin_skill | scientific-literature | `paper-processing` | - | 145 | N | N | N | 0 |
| plugin_skill | scientific-literature | `predictingthepast` | - | 346 | Y | Y | Y | 0 |
| plugin_skill | scientific-literature | `pubmed-database` | - | 131 | Y | Y | Y | 0 |
| plugin_skill | scientific-literature | `uv` | - | 52 | N | Y | N | 0 |
| plugin_skill | scientific-literature | `workflow-skill-creator` | - | 291 | Y | Y | N | 0 |
| user_skill | - | `educational-animation-skill` | 2.1.0 | 142 | Y | Y | N | 0 |
| user_skill | - | `gemini-video-analysis` | 1.1.0 | 75 | Y | Y | Y | 0 |
| user_skill | - | `self-improving-skill-architect` | 1.0.0 | 106 | Y | Y | Y | 0 |
