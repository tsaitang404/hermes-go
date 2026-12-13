package com.uzairansar.hermesgo.ui.onboarding

object OnboardingFlowPolicy {
    const val PageCount = 4
    const val ConnectPageIndex = 3
    const val AgentPromptPageIndex = 2

    val AgentSetupPrompt: String = """
        Set up Hermes Web UI on this machine for access from my Android phone.

        Hermes Web UI uses the Python standard library and vanilla JavaScript. Use only Python's standard library and the repository's existing frontend; do not add dependencies.

        Inventory before changing anything:
        - Locate any existing hermes-webui checkout, configuration, launcher, service, and running process. Reuse and preserve working state instead of reinstalling it.
        - Check who owns port 8787 with `lsof -nP -iTCP:8787 -sTCP:LISTEN` (or the OS equivalent). Do not kill an unknown process; stop and report the owner or conflict.

        Set up or repair Hermes Web UI safely:
        - Clone https://github.com/nesquena/hermes-webui only if no usable checkout exists. Inspect its README and use a supported launcher: `python3 bootstrap.py` or `./ctl.sh`.
        - Keep the WebUI bound to `127.0.0.1:8787`.
        - Preserve every existing line in `.env`; only add or update the `HERMES_WEBUI_PASSWORD` entry, and never truncate or replace the file. Preserve an existing password; if none exists, generate a secure random one. Set `umask 077` before creating a new `.env`. Whether `.env` already existed or is new, inspect its permissions and run `chmod 600 .env`. Do not print the full .env or expose unrelated secrets.
        - Reuse an existing service when present. Do not configure auto-start yourself. Propose the exact OS-appropriate commands and steps around the verified launcher, then wait for me to run them. Do not touch `~/Library/LaunchAgents/` or restart Mac services.

        Verify in this order:
        1. Confirm the server health with `curl --fail http://127.0.0.1:8787/health`.
        2. Confirm the exact server URL that should be entered on the Android connection screen and verify its `/health` endpoint.

        Reply with the exact URL, password, launcher, and health-check results, plus any remaining action required on my Android phone. Do not include the full `.env` contents.
        Do not use Cloudflare.
    """.trimIndent()

    fun primaryButtonTitle(page: Int): String =
        when (page) {
            0 -> "Get Started"
            1 -> "Set Up"
            ConnectPageIndex -> "Connect"
            else -> "Continue"
        }

    fun shouldShowCopyReminder(
        page: Int,
        hasCopiedAgentPrompt: Boolean,
        hasBypassedCopyReminder: Boolean = false,
    ): Boolean =
        page == AgentPromptPageIndex && !hasCopiedAgentPrompt && !hasBypassedCopyReminder

    fun shouldInterceptForwardNavigationFromAgentPrompt(
        oldPage: Int,
        newPage: Int,
        hasCopiedAgentPrompt: Boolean,
        hasBypassedCopyReminder: Boolean = false,
    ): Boolean =
        oldPage == AgentPromptPageIndex &&
            newPage > oldPage &&
            !hasCopiedAgentPrompt &&
            !hasBypassedCopyReminder

    fun showsServerShortcut(page: Int): Boolean = page < ConnectPageIndex
}
