"""Shared helpers of the custom ClickGui tests: connection, opening the GUI, screenshots."""
import os
import sys
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, os.environ.get("SLIME_MCP_KIT_PATH", str(ROOT / ".claude/skills/minecraft-client-testing/tools")))
from mcp_client import McpClient  # noqa: E402

URL = os.environ.get("CONTROLLER_MCP_URL", "http://127.0.0.1:25591/mcp")
OUT = ROOT / "test-mcp-scripts" / "out"
OUT.mkdir(exist_ok=True)

c = McpClient(URL)
c.wait_ready(timeout=120)


def gui(**kw):
    return c.call("gui", **kw)


def config(**values):
    return c.call("config", request="MODIFY_CONFIG", payload=values)


def shot(name, wait=0.45):
    from PIL import Image
    time.sleep(wait)
    image = Image.open(c.call("screenshot", maxWidth=1920, includeImage=False, save=True)["file"]).convert("RGB")
    image.save(OUT / f"{name}.png")
    return image


def open_gui():
    """From any menu to the ClickGui, through its button on the multiplayer screen."""
    for _ in range(20):
        s = gui(action="list")
        name = s.get("class", "")
        if name.endswith("CustomClickGuiScreen"):
            return s
        if name.endswith("MultiplayerScreen"):
            gui(action="click", x=s["width"] - 50, y=15)
        else:
            for e in s.get("elements", []):
                if e.get("text", "").startswith(("Multiplayer", "Proceed", "Continue", "多人", "继续")):
                    gui(action="click", elementId=e["id"])
                    break
        time.sleep(0.5)
    raise SystemExit(f"could not open the ClickGui, stuck on {name}")


def default_bounds(s):
    """x, y, width, height of the window at its default place (the gui tool reports 0 for these widgets)."""
    w, h = min(520, s["width"] - 24), min(300, s["height"] - 24)
    return (s["width"] - w) // 2, (s["height"] - h) // 2, w, h


def settings():
    """Every setting of SlimefunHelper as {path: value}."""
    flat = {}

    def walk(node, path):
        for key, value in node.items():
            if isinstance(value, dict):
                walk(value, f"{path}.{key}")
            else:
                flat[f"{path}.{key}"[1:]] = value
    walk(c.call("config", request="GET_CONFIG", payload={"slimefunhelper": {}})["payload"]["slimefunhelper"], "")
    return flat


def changed(action):
    """Runs the action and returns {path: (before, after)} of the settings it changed."""
    before = settings()
    action()
    time.sleep(0.15)
    after = settings()
    return {k: (before.get(k), after.get(k)) for k in before.keys() | after.keys() if before.get(k) != after.get(k)}


failures = []


def check(name, ok, detail=""):
    print("ok  " if ok else "FAIL", name, detail)
    if not ok:
        failures.append(name)


def js(code):
    """Runs code in the client; needs enableExecuteJs in run/config/controller-mcp.json (off by default)."""
    return c.call("execute_js", code=code)


def sheet(names, out, cols=2):
    from PIL import Image
    images = [Image.open(OUT / f"{n}.png") for n in names]
    w, h = images[0].size
    result = Image.new("RGB", (w * cols, h * -(-len(images) // cols)))
    for i, image in enumerate(images):
        result.paste(image, (i % cols * w, i // cols * h))
    result.save(OUT / f"{out}.png")
