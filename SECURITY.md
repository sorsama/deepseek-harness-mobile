# Security

See [docs/SECURITY.md](docs/SECURITY.md) for the full trust model — read it before exposing a
harness to your network.

## Reporting a vulnerability

Two private channels, either is fine — please do not open a public issue:

- **[Report a vulnerability](https://github.com/sorsama/deepseek-harness-mobile/security/advisories/new)**
  on the Security tab, which keeps the report and the discussion private on GitHub.
- Email **sor@zyphite.com**.

Useful things to include: what an attacker can do, the steps to reproduce it, the app version and
distribution (GitHub APK, Google Play, or iOS beta), the harness version, and how the app was
connected (built-in harness, Termux, `adb reverse`, LAN, HTTPS proxy, or relay).

## Already known, and not a vulnerability in this app

Since harness 0.1.2, every `/api` call requires a browser session obtained by exchanging the startup
launch token, while the `Host`/`Origin` fence guards against untrusted authorities. However, plain
HTTP in LAN mode still transmits the session cookie, prompts, files and API keys without
encryption — only a trusted network, an HTTPS reverse proxy / native HTTPS, or `dsh-relay`
(encrypted, pinned certificate, bearer token) protects traffic in transit. Behind any mode, signing
in grants shell-equivalent access to the harness host. On the built-in Android harness, commands
cannot run in a kernel sandbox; **Ask me first** is a confirmation gate, not a sandbox.

Reports of those documented properties on their own are not needed. Ways to bypass the trust fence,
bearer check, certificate pin, WebView isolation, or anything this app does beyond what that model
already permits, very much are.
