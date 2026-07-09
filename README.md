# Blender MCP Setup

Notes for connecting Claude Code (or any MCP client) to a running Blender instance,
using the **official Blender Lab MCP server**.

Reproduced on: Blender 5.1.2, Linux x86_64.

## Architecture

The piece most people miss: the Blender add-on does **not** speak MCP. It exposes a small
custom protocol over a TCP socket (null-byte-delimited JSON, `{"type": "execute", "code": …,
"strict_json": …}`). A separate `blender-mcp` process translates MCP into that protocol.

```
Claude Code  ⇐ MCP/stdio ⇒  blender-mcp  ⇐ TCP 127.0.0.1:9876 ⇒  Blender add-on
```

Both halves must be installed. The add-on ships via Blender's extensions repo; the
`blender-mcp` server does not.

## Part 1 — The Blender add-on

Inside Blender:

1. Add the Blender Lab [extensions repository](https://docs.blender.org/manual/en/latest/editors/preferences/extensions.html#repositories): `https://lab.blender.org/`
2. `Edit > Preferences > Extensions > Get Extensions`, search for **MCP**, install and enable it.
3. In the add-on preferences, click **Start MCP Server** (or tick auto-start).

It installs to `~/.config/blender/<version>/extensions/user_default/mcp/` and listens on
`localhost:9876` by default.

Verify the add-on is listening:

```bash
ss -ltn | grep 9876
# LISTEN 0  5  127.0.0.1:9876  0.0.0.0:*
```

For headless use there is a CLI command instead of the preferences button:

```bash
blender --background file.blend --command blender_mcp
```

## Part 2 — The `blender-mcp` server

The official server requires **Python ≥ 3.10**. Check the system interpreter first:

```bash
python3 --version
```

If that is older than 3.10 (this machine had 3.6), use the Python that Blender bundles.
Do **not** `pip install` into Blender's own `site-packages` — a Blender update wipes it.
Create an isolated venv from that interpreter instead:

```bash
BLENDER_PY=/home/minecraft/Apps/blender-5.1.2-linux-x64/5.1/python/bin/python3.13
VENV=/home/minecraft/.local/share/blender-mcp-venv

"$BLENDER_PY" --version          # expect 3.13.x
"$BLENDER_PY" -m venv "$VENV"
"$VENV/bin/python" -m pip install --upgrade pip
```

Install the official server (subdirectory `mcp` of the Blender Lab repo):

```bash
"$VENV/bin/python" -m pip install \
  "git+https://projects.blender.org/lab/blender_mcp.git#subdirectory=mcp"

ls -l "$VENV/bin/blender-mcp"    # console entry point
```

> `projects.blender.org` returns HTTP 403 to `curl` and to non-browser user agents
> (Cloudflare). `git clone` and `pip install git+…` work against it regardless — only the
> web pages are blocked. Read the docs in a browser.

## Part 3 — Verify before registering

Drive a real MCP stdio handshake at the binary. This confirms the server starts and
enumerates tools, independent of any client config:

```bash
VENV=/home/minecraft/.local/share/blender-mcp-venv

printf '%s\n' \
 '{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2024-11-05","capabilities":{},"clientInfo":{"name":"probe","version":"1"}}}' \
 '{"jsonrpc":"2.0","method":"notifications/initialized"}' \
 '{"jsonrpc":"2.0","id":2,"method":"tools/list","params":{}}' \
 | timeout 30 "$VENV/bin/blender-mcp" 2>/dev/null \
 | python3 -c "
import sys, json
for line in sys.stdin:
    line = line.strip()
    if not line:
        continue
    try:
        m = json.loads(line)
    except ValueError:
        continue
    if m.get('id') == 1:
        print('initialize OK ->', m.get('result', {}).get('serverInfo'))
    if m.get('id') == 2:
        tools = m.get('result', {}).get('tools', [])
        print('tools:', len(tools))
"
```

Expected:

```
initialize OK -> {'name': 'blender-mcp', 'version': '1.28.1'}
tools: 26
```

## Part 4 — Register with Claude Code

User scope makes it available in every project, not just this directory:

```bash
claude mcp add blender --scope user -- \
  /home/minecraft/.local/share/blender-mcp-venv/bin/blender-mcp

claude mcp list
# blender: /home/…/blender-mcp - ✔ Connected
```

Equivalent manual config, if you would rather edit `~/.claude.json` directly:

```json
{
  "mcpServers": {
    "blender": {
      "command": "/home/minecraft/.local/share/blender-mcp-venv/bin/blender-mcp",
      "args": []
    }
  }
}
```

**MCP servers load at startup.** Restart Claude Code, then check `/mcp`, before expecting
the tools to appear.

## Tools

26 tools across four areas:

| Area | Examples |
| --- | --- |
| Scene inspection | `get_objects_summary`, `get_object_detail_summary`, `get_blendfile_summary_datablocks` |
| Rendering & capture | `render_viewport_to_path`, `render_thumbnail_to_path`, `get_screenshot_of_window_as_image` |
| Documentation | `search_api_docs`, `search_manual_docs`, `get_python_api_docs` |
| Execution | `execute_blender_code` |

Most `get_blendfile_summary_*` tools have a `_for_cli` twin for headless/background use.

## Safety

`execute_blender_code` runs **arbitrary Python inside your live Blender session**, against
whatever `.blend` is currently open, with no undo guarantee. This is inherent to the add-on's
design. Save your work before pointing a model at it.

The add-on binds to `127.0.0.1` and its manifest declares the network permission as
*"Runs a local TCP socket server for MCP client communication"*. Do not rebind it to a
public interface — the socket executes any Python it is handed, unauthenticated.

## Troubleshooting

| Symptom | Cause |
| --- | --- |
| `claude mcp list` shows connected, but tools call fails | Blender is not running, or the add-on's server was never started. Check `ss -ltn \| grep 9876`. |
| Tools missing after `claude mcp add` | Servers load at startup — restart Claude Code. |
| `pip install` fails with a Python version error | You used the 3.6 system interpreter, not Blender's bundled 3.13. |
| Browser/`curl` 403 on `projects.blender.org` | Cloudflare blocks non-browser agents. `git`/`pip` still work. |
| Add-on gone after a Blender upgrade | Expected if you installed into Blender's `site-packages`. The venv in `~/.local/share` survives; the add-on itself reinstalls from the extensions repo. |

## Paths on this machine

| What | Where |
| --- | --- |
| Blender | `/home/minecraft/Apps/blender-5.1.2-linux-x64/blender` |
| Bundled Python | `…/blender-5.1.2-linux-x64/5.1/python/bin/python3.13` |
| Add-on | `~/.config/blender/5.1/extensions/user_default/mcp/` |
| Server venv | `~/.local/share/blender-mcp-venv/` |
| Client config | `~/.claude.json` |

## References

- [MCP Server — Blender](https://www.blender.org/lab/mcp-server/)
- [lab/blender_mcp — Blender Projects](https://projects.blender.org/lab/blender_mcp)
- [Issue tracker](https://projects.blender.org/lab/blender_mcp/issues)
