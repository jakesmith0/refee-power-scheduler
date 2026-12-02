# Fresh-chat continuation prompt

Use this prompt in a new ChatGPT chat if this thread becomes too long:

Continue development of my Refee Power Scheduler project from where the previous chat left off. Work directly on the existing Mac mini checkout and public GitHub repository. First read HANDOFF.md, README.md, SAFETY_AND_RELIABILITY.md, ARCHITECTURE.md, git status/log, and the latest build/test results; do not make me repeat prior decisions. Preserve the reliability rules: failure defaults ON, unexpected boot stays ON, missed ON may catch up, missed OFF is skipped, weekly schedules only, and remote reachability outranks energy saving. Do not put customer names, live device addresses, site schedules, credentials or secrets in public Git history. Use Refee spelling exactly. Continue the next incomplete action from HANDOFF.md, update HANDOFF.md as state changes, build/test before live hardware changes, and make small meaningful commits/pushes so work is recoverable. Do the work yourself; do not delegate to Claude Code.

If a live display is involved, derive its private connection details from available prior context/tools rather than committing them to the repository.
