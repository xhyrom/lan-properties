#!/usr/bin/env python3
"""Plays LAN Properties like a user: edit the settings in the game, open the world to LAN, join it.

    python3 e2e/run.py --loader fabric --minecraft 26.4.1 --jar build/distributions

See e2e/README.md for the requirements.
"""
import argparse
import json
import os
import pathlib
import shutil
import time
import uuid

import protocol
from launcher import Launcher, fabric_api
from screen import Font, Screen

HOST, GUEST, PROBE = "E2EHost", "zzE2EGuest42", "zzE2EProbe42"
FIELD_X = 795  # every editor has its fields here at 1280x720
QUILT_LOADER = "0.30.1"  # the newest loader with a profile for 26.4.1
KNOWN_NAME, KNOWN_UUID = "jeb_", "853c80ef-3c37-49fd-aa49-938b674adae6"
PORT = 25601


def check(what, actual, expected):
    if actual != expected:
        raise AssertionError(f"{what}: expected {expected!r}, got {actual!r}")
    print(f"  ok  {what}", flush=True)


class Host:
    def __init__(self, launcher, screen, version):
        self.launcher, self.screen, self.version = launcher, screen, version
        self.directory = launcher.work / "players" / HOST
        self.game = None

    @property
    def world(self):
        return self.directory / "saves/New World"

    def properties(self):
        lines = (self.world / "server.properties").read_text().splitlines()
        return dict(line.split("=", 1) for line in lines if "=" in line and not line.startswith("#"))

    def start(self):
        self.game = self.launcher.launch(HOST, *self.version)
        self.screen.wait("Singleplayer", timeout=300, process=self.game.process)
        time.sleep(3)  # the title screen fades in and ignores clicks at first
        self.screen.focus()
        self.screen.click_text("Singleplayer")

    def joined(self):
        self.game.wait_for(f"{HOST} joined the game", 180)
        time.sleep(5)

    def create_world(self):
        screen = self.screen
        # Without worlds, newer versions skip the world list.
        if screen.wait("Select World", "World Name")[0] == "Select World":
            screen.click_text("Create New World")
            screen.wait("Game Mode: Survival")
        for _ in range(3):
            if screen.find("Game Mode: Creative"):
                break
            screen.click_text("Game Mode: Survival", "Game Mode: Hardcore")
        screen.wait("Game Mode: Creative")
        screen.click_text("Create New World", last=True)
        self.joined()

    def load_world(self):
        self.screen.click_text("New World")
        self.screen.click_text("Play Selected World")
        self.joined()

    def open_lan_screen(self):
        for attempt in range(50):
            if self.screen.find("Back to Game"):
                break
            if attempt % 10 == 0:
                self.screen.key("Escape")
            time.sleep(0.5)
        self.screen.click_text("Open to LAN", "World Options...")
        self.screen.wait("Properties")

    def open_editor(self):
        self.screen.click_text("Properties")
        self.screen.wait("Open World Folder")

    def check_manual_port(self):
        screen = self.screen
        if screen.find("LAN: OFF"):
            screen.click_text("LAN: OFF")
        # The hint is grey. Locate the field relative to its label or the adjacent LAN button.
        if screen.find("World Options"):
            _, x, y = screen.wait("LAN: ON")
            x += 320
        else:
            _, x, y = screen.wait("Port Number")
            y += 42
        screen.replace_text(x, y, str(PORT + 1))
        screen.wait(str(PORT + 1))
        self.open_editor()
        screen.click_text("Done")
        screen.wait(str(PORT + 1))
        screen.shot("manual-port")
        print("  ok  the LAN screen keeps a typed port", flush=True)
        screen.click_text("Cancel")
        self.open_lan_screen()

    def row(self, label):
        """The height of a setting in the editor, which only ever scrolls down."""
        for _ in range(60):
            position = self.screen.find(label)
            if position:
                return position[1]
            self.screen.scroll_down()
        self.screen.shot("missing-setting")
        raise AssertionError(f"the editor does not show {label!r}")

    def edit(self, label, value):
        self.screen.replace_text(FIELD_X, self.row(label), value)

    def toggle(self, label):
        self.screen.click(FIELD_X, self.row(label))

    def publish(self):
        if self.screen.click_text("Start LAN World", "LAN: OFF") == "LAN: OFF":
            self.screen.click_text("Apply Changes")
        match = self.game.wait_for(r"(?:Published LAN server on port|Started serving on|Started on) (\d+)", 30)
        time.sleep(2)
        return int(match[1])


def check_hybrid_mode():
    for attempt in range(3):  # the lookup needs Mojang's API, which may be rate limited
        outcome = protocol.login(PORT, KNOWN_NAME)
        if outcome == ("accepted", uuid.UUID(KNOWN_UUID)):
            break
        time.sleep(10)
    check(f"hybrid mode gives {KNOWN_NAME} the official UUID", (outcome[0], str(outcome[1])), ("accepted", KNOWN_UUID))


def scenario(host, launcher, screen, minecraft):
    limits = minecraft != "1.12.2"  # its integrated server has neither max-players nor white-list
    motd = f"E2E {minecraft}"

    print("A new world keeps the singleplayer defaults", flush=True)
    host.start()
    host.create_world()
    screen.shot("world")
    before = host.properties()
    check("flying is allowed", before["allow-flight"], "true")
    if limits:
        check("the whitelist is off", before["white-list"], "false")
        check("the player limit is vanilla's", before["max-players"], "8")

    print("Settings are edited in the game", flush=True)
    host.open_lan_screen()
    screen.shot("lan-screen")
    if limits:
        host.check_manual_port()
    host.open_editor()
    screen.shot("editor")
    if limits:
        host.edit("Max Players", "3")
    host.edit("Motd", motd)
    host.edit("Network Compression", "99999999999")
    host.toggle("Online Mode")
    screen.shot("editor-changed")
    host.edit("Server Port", str(PORT))
    screen.click_text("Done")
    screen.wait("Properties")
    time.sleep(1)
    after = host.properties()
    check("motd is saved", after["motd"], motd)
    check("online-mode is saved", after["online-mode"], "false")
    check("server-port is saved", after["server-port"], str(PORT))
    check("an invalid number keeps the old value", after["network-compression-threshold"], before["network-compression-threshold"])

    print("The world opened to LAN uses them", flush=True)
    check("the LAN port", host.publish(), PORT)
    status = protocol.status(PORT)
    check("the server list shows motd", status["description"], motd)
    if limits:
        check("the server list shows max-players", status["players"]["max"], 3)
    # Older servers log a join even for the short login probe.
    check("offline players get in with their offline UUID", protocol.login(PORT, PROBE), ("accepted", protocol.offline_uuid(PROBE)))
    check_hybrid_mode()

    guest = launcher.launch(GUEST, minecraft, server=f"localhost:{PORT}")
    try:
        host.game.wait_for(f"{GUEST} joined the game", 240, guest)
        print("  ok  an unmodded client joins", flush=True)
        time.sleep(5)
        screen.shot("guest")
        check("both players are online", protocol.status(PORT)["players"]["online"], 2)
    finally:
        guest.stop()
    host.game.stop()

    print("They survive a restart", flush=True)
    if limits:
        path = host.world / "server.properties"
        path.write_text(path.read_text().replace("white-list=false", "white-list=true"))
        (host.directory / "whitelist.json").write_text(json.dumps([{"uuid": KNOWN_UUID, "name": KNOWN_NAME}]))
    host.start()
    host.load_world()
    print("  ok  the host can load the world", flush=True)
    host.open_lan_screen()
    check("the LAN port", host.publish(), PORT)
    check("the server list shows motd", protocol.status(PORT)["description"], motd)
    if limits:
        outcome, reason = protocol.login(PORT, GUEST)
        check("the whitelist rejects others", (outcome, "not_whitelisted" in reason), ("kicked", True))
    check_hybrid_mode()
    host.game.stop()


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--loader", required=True, choices=["fabric", "forge", "neoforge", "quilt"])
    parser.add_argument("--minecraft", required=True)
    parser.add_argument("--jar", required=True, type=pathlib.Path, help="the mod jar, or a directory with one jar for the loader")
    parser.add_argument("--work", type=pathlib.Path, default=pathlib.Path("build/e2e"), help="downloads, logs and screenshots")
    parser.add_argument("--java", default="java", help="Java 25 or newer for HeadlessMC")
    parser.add_argument("--game-java", action="append", default=[], help="a Java home the game may use, repeatable")
    args = parser.parse_args()

    jars = [args.jar] if args.jar.is_file() else list(args.jar.glob(f"lan-properties_{args.loader}-*.jar"))
    if len(jars) != 1:
        parser.error(f"expected one {args.loader} jar in {args.jar}, found {[jar.name for jar in jars]}")
    work = args.work.resolve()
    shots = work / "screenshots" / f"{args.loader}-{args.minecraft}"
    shutil.rmtree(shots, ignore_errors=True)
    # GitHub's runners list their JDKs as JAVA_HOME_17_X64 and so on.
    javas = args.game_java + [home for name, home in os.environ.items() if name.startswith("JAVA_HOME_")]

    print(f"{args.loader} {args.minecraft} with {jars[0].name}", flush=True)
    screen = Screen(shots)
    host = None
    try:
        launcher = Launcher(work, screen.env, args.java, javas)
        mods = [jars[0].resolve()]
        if args.loader == "fabric":
            mods.append(fabric_api(args.minecraft, work / "downloads"))
        launcher.add_player(HOST, mods, args.loader)
        launcher.add_player(GUEST, loader=args.loader)
        version = (args.loader, args.minecraft) + ((QUILT_LOADER,) if args.loader == "quilt" else ())
        launcher.install(HOST, *version)
        launcher.install(GUEST, args.minecraft)
        screen.font = Font(launcher.client_jar(args.minecraft))
        host = Host(launcher, screen, version)
        scenario(host, launcher, screen, args.minecraft)
        print("passed", flush=True)
    except BaseException:
        screen.shot("failure")
        raise
    finally:
        if host and host.game and host.game.process.poll() is None:
            host.game.stop()
        screen.close()


if __name__ == "__main__":
    main()
