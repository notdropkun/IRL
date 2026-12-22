# IRL skill inventory

Inventory recorded on 2026-12-06. Project skills live under `.agents/skills` and travel with the source backup. Each linked directory entry opens its `SKILL.md`.

## Recovered from the backup

All eight appeared in Codex’s skill catalogue for this workspace when recovery started. The seven Google skills retain the backup versions. Their original upstream commit was unrecorded. [Official Android skills catalogue](https://developer.android.com/tools/agents/android-skills/browse)

| Skill and location | Source | Purpose |
| --- | --- | --- |
| [adaptive](../.agents/skills/adaptive/SKILL.md) | Google Android skills via the IRL backup | Adapt Compose layouts and inputs to screen sizes and device types. |
| [android-intent-security](../.agents/skills/android-intent-security/SKILL.md) | Google Android skills via the IRL backup | Review Android components and Intent handling. |
| [android-permissions-security](../.agents/skills/android-permissions-security/SKILL.md) | Google Android skills via the IRL backup | Review permissions and IPC protections. |
| [edge-to-edge](../.agents/skills/edge-to-edge/SKILL.md) | Google Android skills via the IRL backup | Implement edge-to-edge layouts and handle system insets. |
| [irl-android-engineer](../.agents/skills/irl-android-engineer/SKILL.md) | IRL project via the backup | Preserve project-specific Android behavior, test expectations, and release practices. |
| [jetpack-compose-performance](../.agents/skills/jetpack-compose-performance/SKILL.md) | Google Android skills via the IRL backup | Diagnose recomposition and rendering overhead. |
| [navigation-3](../.agents/skills/navigation-3/SKILL.md) | Google Android skills via the IRL backup | Reference for Navigation 3. IRL currently uses Navigation Compose 2.9.7. |
| [testing-setup](../.agents/skills/testing-setup/SKILL.md) | Google Android skills via the IRL backup | Set up unit, UI, screenshot, and device test infrastructure. |

## Installed from Google’s catalogue

Codex Skill Installer copied these five Apache-2.0 packages into the project from [Google’s Android Skills repository at the reviewed revision](https://github.com/android/skills/tree/34c494c3338b336e14c8b7af7f64da7c119a7884). Each installation includes the upstream license and bundled references and scripts where supplied.

| Official identifier and location | Repository path | Purpose |
| --- | --- | --- |
| [android-cli](../.agents/skills/android-cli/SKILL.md) | `devtools/android-cli` | Reference for Android CLI device, SDK, emulator, and artifact workflows. |
| [anr-audit-and-fix](../.agents/skills/anr-audit-and-fix/SKILL.md) | `performance/anr-audit-and-fix` | Find ANR risks and diagnose ANR traces. |
| [android-profiler](../.agents/skills/android-profiler/SKILL.md) | `profilers/android-profiler` | Record and analyze performance traces, including jank and memory profiles. |
| [r8-analyzer](../.agents/skills/r8-analyzer/SKILL.md) | `performance/r8-analyzer` | Diagnose shrinker configuration and keep rules for minified releases. |
| [play-policy-insights](../.agents/skills/play-policy-insights/SKILL.md) | `play/play-policy-insights` | Audit Google Play policy when assessing store distribution. |

Codex’s local `skills/list` rescan discovered all 13 project skills, enabled, with zero skill errors. The five packages supply agent instructions. Use their separately documented tools and dependencies when running the corresponding workflows. The optional `agp-9-upgrade` skill is unnecessary for this restore because IRL already uses AGP 9.5.3. `navigation-event` is relevant to a future predictive-back change. This restore keeps the existing navigation implementation.

## Added after the 2026-12-06 inventory

| Skill and location | Source | Purpose |
| --- | --- | --- |
| [watch](../.agents/skills/watch/SKILL.md) | Installed 2026-12-16 from [bradautomates/claude-video](https://github.com/bradautomates/claude-video) | Watch a video URL or local recording and answer questions about it. Configured for this project with `WATCH_ENGINE="local"`, `WATCH_DETAIL="efficient"`, and `WATCH_WHISPER_BACKEND="none"` in `%USERPROFILE%\.config\watch\.env`; local watching requires `yt-dlp`, `ffmpeg`, and `deno` on `PATH`. |

The project now carries 14 skills under `.agents/skills`.

## ECC Universal

The historical 2.2.3 guided install timed out during apply. This Windows installation showed no ECC npm global installation, npx cache entry, Codex plugin, or managed skill directory. ECC’s tagged release documents a broad harness with planning and verification skills, agents, and optional hooks. IRL already has Android-specific guidance and the session includes Superpowers. The restore skipped the retry. [ECC 2.2.3 source and release](https://github.com/affaan-m/ECC/releases/tag/v2.2.3)

## Host and session skills

These are the skill groups listed for this recovery session. The location column is relative to `%USERPROFILE%/.codex`. App and plugin availability can vary by host and account. Skill Creator and Skill Installer are built in and were available without installation.

| Source | Location | Skills | Purpose |
| --- | --- | --- | --- |
| OpenAI system | `skills/.system` | `create-statusline`, `imagegen`, `openai-docs`, `review-agent`, `skill-creator`, `skill-installer` | Status line setup, image generation, OpenAI docs, review agents, skill creation, and skill installation. |
| Codex App Tools | `plugins/cache/openai-bundled/codex-app-tools/26.1201.41126/skills` | `desktop-review` | Inline code reviews in Codex desktop. |
| Computer Use | `plugins/cache/openai-bundled/computer-use/26.1201.41126/skills` | `computer-use` | Windows app interaction. |
| Spotify | `plugins/cache/openai-curated-remote/app-68de829bf7648191acd70a907364c67c/4.4.0/skills` | `browse-collections`, `build-playlists`, `control-playback`, `manage-library`, `now-playing`, `search-spotify` | Spotify search, playlists, playback, and library. |
| Composio | `plugins/cache/openai-curated-remote/app-6a58503580c08191b78cc5bdaf4eba6e/2.0.1/skills` | `composio` | Connected-service workflows. |
| Canva | `plugins/cache/openai-curated-remote/canva/17.0.4/skills` | `canva-agent-guide`, `canva-autofill`, `canva-brand-check`, `canva-bulk-create`, `canva-cli`, `canva-create-flyer`, `canva-design-feedback`, `canva-edit-design`, `canva-implement-feedback`, `canva-instagram-post`, `canva-product-ad`, `canva-resize-for-social-media`, `canva-social-media-campaign`, `canva-thumbnail-maker` | Canva design and production. |
| Codex Security | `plugins/cache/openai-curated-remote/codex-security/0.1.34/skills` | `assess-patch-risk`, `attack-path-analysis`, `check-skills`, `cloud-findings`, `deep-security-scan`, `define-security-policy`, `finding-discovery`, `fix-finding`, `propose-security-hardening`, `publish-findings`, `resolve-dependency-alert`, `security-diff-scan`, `security-scan`, `threat-model`, `threat-model-visualize`, `track-findings`, `triage-finding`, `validation`, `verify-fix`, `vulnerability-writeup` | Defensive security review, findings, and patch verification. |
| Figma | `plugins/cache/openai-curated-remote/figma/25.0.0/skills` | `figma-3d-transforms`, `figma-code-connect`, `figma-code-workflows`, `figma-create-new-file`, `figma-design-to-code`, `figma-generate-design`, `figma-generate-diagram`, `figma-generate-library`, `figma-generative-plugins`, `figma-implement-motion`, `figma-shaders`, `figma-spec`, `figma-swiftui`, `figma-use`, `figma-use-figjam`, `figma-use-motion`, `figma-use-slides`, `figma-weave-workflows` | Figma design, diagrams, and code workflows. |
| Notion | `plugins/cache/openai-curated-remote/notion/3.0.9/skills` | `notion-build-my-engineering-wiki`, `notion-create-my-team-handbook`, `notion-database-designer`, `notion-knowledge-capture`, `notion-meeting-prep`, `notion-organize-my-semester`, `notion-plan-marketing-campaigns`, `notion-research-documentation`, `notion-set-up-my-project`, `notion-setup`, `notion-spec-to-implementation`, `notion-weekly-project-digest` | Notion workspace and knowledge workflows. |
| Pages | `plugins/cache/openai-curated-remote/pages/0.1.42/skills` | `maintain-space`, `manage-schedules`, `organize-space`, `page-comments`, `write-page` | ChatGPT Pages and Space workflows. |
| Plugin Management | `plugins/cache/openai-curated-remote/plugin-management/0.1.0/skills` | `plugin-management` | Plugin discovery and permissions. |
| Sites | `plugins/cache/openai-curated-remote/sites/1.1.7/skills` | `sites`, `sites-remix` | Website creation and remixing. |
| Superpowers | `plugins/cache/openai-curated-remote/superpowers/7.0.1/skills` | `brainstorming`, `diagnosing-superpowers`, `dispatching-parallel-agents`, `executing-plans`, `finishing-a-development-branch`, `receiving-code-review`, `requesting-code-review`, `subagent-driven-development`, `systematic-debugging`, `test-driven-development`, `using-git-worktrees`, `using-superpowers`, `verification-before-completion`, `writing-plans`, `writing-skills` | Planning, implementation, debugging, and verification workflows. |
| Vercel | `plugins/cache/openai-curated-remote/vercel/0.54.1/skills` | `access-protected-vercel-deployment`, `ai-gateway`, `ai-sdk`, `auth`, `bootstrap`, `build-agents`, `cdn-caching`, `chat-sdk`, `create-a-backend`, `custom-metrics`, `deployments-cicd`, `domains`, `env-vars`, `eve`, `flags-sdk`, `is-agentic`, `knowledge-update`, `marketplace`, `microfrontends`, `queues`, `react-best-practices`, `routing-middleware`, `runtime-cache`, `vercel-agent`, `vercel-cli`, `vercel-connect`, `vercel-firewall`, `vercel-functions`, `vercel-sandbox`, `vercel-services`, `vercel-storage`, `verification`, `workflow` | Vercel development and operations. |
| Visualize | `plugins/cache/openai-bundled/visualize/1.0.130/skills` | `visualize` | Interactive visuals. |
| Pets | `plugins/cache/openai-curated-remote/work-pets/0.1.6/skills` | `create-pet`, `pets`, `update-pet` | ChatGPT Work pets. |
| documents | `plugins/cache/openai-primary-runtime/documents/26.1205.10035/skills` | `documents` | Word documents. |
| pdf | `plugins/cache/openai-primary-runtime/pdf/26.1205.10035/skills` | `pdf` | PDFs. |
| presentations | `plugins/cache/openai-primary-runtime/presentations/26.1205.10035/skills` | `presentations` | Slides and presentations. |
| spreadsheets | `plugins/cache/openai-primary-runtime/spreadsheets/26.1205.10035/skills` | `excel-live-control`, `spreadsheets` | Workbooks and Excel. |
| template-creator | `plugins/cache/openai-primary-runtime/template-creator/26.1205.10035/skills` | `template-creator` | Reusable artifact templates. |

## Plugins and connected apps

The signed-in `codex plugin list` reported 26 installed and enabled plugin entries across three marketplaces, including two Visualize distributions.

- **Codex bundled** — Browser, Codex App Tools, Computer Use, Unified Computer Use, and Visualize.
- **OpenAI primary runtime** — Documents, PDF, Presentations, Spreadsheets, and Template Creator.
- **OpenAI curated marketplace** — Canva, Codex Security, Composio, Default Templates, Figma, GitHub, Notion, Pages, Pets, Plugin Management, Quizlet, Sites, Spotify, Superpowers, Vercel, and Visualize.
- **Other connected tools exposed to this session** — Atlassian, ChatGPT Space, Codex Document Control, Hotline, Linear, Safety Settings, and Search Service.
- **Project scope** — IRL has independent skill directories. No project plugin was installed.

