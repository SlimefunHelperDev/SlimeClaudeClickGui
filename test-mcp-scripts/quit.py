"""Quits the test client on CONTROLLER_MCP_URL through its own title screen."""
import time

from kit import gui

gui(action="close")
for _ in range(10):
    found = [e for e in gui(action="list").get("elements", []) if e.get("text") == "Quit Game"]
    if found:
        try:
            gui(action="click", elementId=found[0]["id"])
        except Exception:
            pass  # the client is gone before it can answer
        break
    gui(action="key", keyCode=256)
    time.sleep(0.4)
