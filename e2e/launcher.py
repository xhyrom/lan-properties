"""Runs clients through HeadlessMC, one offline account and game directory per player."""
import hashlib
import json
import os
import re
import shutil
import signal
import subprocess
import time
import urllib.parse
import urllib.request
import zipfile

HEADLESSMC = "https://github.com/headlesshq/headlessmc/releases/download/3.0.0-RC9/headlessmc.jar"
HEADLESSMC_SHA256 = "a343a7c51e48c566a5cd408bd0012ddf091ea105ecc31daff00af600d3a7218a"

OPTIONS = """\
onboardAccessibility:false
skipMultiplayerWarning:true
joinedFirstServer:true
tutorialStep:none
lang:en_us
guiScale:2
renderDistance:2
simulationDistance:5
maxFps:20
pauseOnLostFocus:false
narrator:0
soundCategory_master:0.0
fullscreen:false
"""


def fetch(url):
    request = urllib.request.Request(url, headers={"User-Agent": "lan-properties-e2e"})
    with urllib.request.urlopen(request, timeout=120) as response:
        return response.read()


def download(url, path, algorithm, digest):
    if not path.exists():
        data = fetch(url)
        if hashlib.new(algorithm, data).hexdigest() != digest:
            raise ValueError(f"checksum mismatch for {url}")
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
    return path


def fabric_api(version, directory):
    query = urllib.parse.urlencode({"game_versions": json.dumps([version]), "loaders": '["fabric"]'})
    release = json.loads(fetch(f"https://api.modrinth.com/v2/project/fabric-api/version?{query}"))[0]
    file = next(file for file in release["files"] if file["primary"])
    return download(file["url"], directory / file["filename"], "sha512", file["hashes"]["sha512"])


class Game:
    """A running client. HeadlessMC and the game share a process group."""

    def __init__(self, process, directory):
        self.process, self.directory = process, directory

    def log(self):
        path = self.directory / "logs/latest.log"
        return path.read_text(errors="replace") if path.exists() else ""

    def wait_for(self, pattern, timeout, guest=None):
        end = time.monotonic() + timeout
        while time.monotonic() < end:
            match = re.search(pattern, self.log())
            if match:
                return match
            if self.process.poll() is not None:
                raise AssertionError(f"the game exited with {self.process.returncode} while waiting for {pattern!r}")
            if guest and guest.process.poll() is not None:
                raise AssertionError(f"guest exited with {guest.process.returncode} before joining")
            time.sleep(0.5)
        raise AssertionError(f"{pattern!r} did not appear in the log within {timeout}s")

    def stop(self):
        # HeadlessMC can exit before Minecraft has saved and released session.lock.
        end = time.monotonic() + 90
        try:
            os.killpg(self.process.pid, signal.SIGTERM)
            while time.monotonic() < end:
                self.process.poll()
                os.killpg(self.process.pid, 0)
                time.sleep(0.25)
            os.killpg(self.process.pid, signal.SIGKILL)
        except ProcessLookupError:
            self.process.wait()
            return
        self.process.wait()
        raise AssertionError("the game did not shut down within 90s")


class Launcher:
    def __init__(self, work, env, java, game_javas):
        self.work, self.env, self.java = work, env, java
        self.jar = download(HEADLESSMC, work / "headlessmc.jar", "sha256", HEADLESSMC_SHA256)
        self.game_javas = game_javas

    def _command(self, player, *args):
        # Offline accounts may only render to Xvfb, which this flag makes HeadlessMC check.
        return [self.java, "-Dhmc.xvfb.check=true", "-jar", str(self.jar), *args], \
            dict(self.env, HMC_FILES_LOCATION=str(self.work / "headlessmc" / player))

    def _output(self, name):
        path = self.work / "logs" / f"{name}.log"
        path.parent.mkdir(exist_ok=True)
        return path.open("wb")

    def add_player(self, name, mods=(), loader=None):
        config = self.work / "headlessmc" / name
        shutil.rmtree(config, ignore_errors=True)
        config.mkdir(parents=True)
        directory = self.work / "players" / name
        shutil.rmtree(directory, ignore_errors=True)
        (directory / "mods").mkdir(parents=True)
        for mod in mods:
            shutil.copy(mod, directory / "mods")
        (directory / "options.txt").write_text(OPTIONS)
        settings = {
            "hmc.files.mc": self.work / "minecraft", "hmc.files.game": directory, "hmc.files.game-for-each-version": "false",
            "hmc.jline.enabled": "false", "hmc.updater.enabled": "false",
        }
        if self.game_javas:
            settings["hmc.java.versions"] = ",".join(self.game_javas)
        (config / "config.properties").write_text("".join(f"{key}={value}\n" for key, value in settings.items()))
        self._login(name)
        if loader == "quilt":
            self._plugin(name, "quilt")
        return directory

    def _plugin(self, name, plugin):
        command, env = self._command(name)
        result = subprocess.run(command, env=env, input=f"plugin download {plugin}\nexit\n", text=True,
                                stdout=subprocess.PIPE, stderr=subprocess.STDOUT, timeout=300)
        installed = list((self.work / "headlessmc" / name / "plugins").glob(f"{plugin}-*.jar"))
        if not installed:
            raise RuntimeError(f"could not install the HeadlessMC {plugin} plugin: {result.stdout[-800:]}")

    def _login(self, name):
        command, env = self._command(name, "login", "--provider", "offline")
        process = subprocess.Popen(command, env=env, stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        # HeadlessMC drops whatever is buffered beyond the current line, so answer prompt by prompt.
        output = b""
        for prompt, answer in ((b"name", name), (b"uuid", ""), (b"token", ""), (b"type", "legacy")):
            seen = b""
            while not (prompt in seen and seen.rstrip().endswith(b":")):
                byte = process.stdout.read(1)
                if not byte:
                    raise RuntimeError(f"HeadlessMC login failed: {(output + seen).decode(errors='replace')}")
                seen += byte
            output += seen
            process.stdin.write(f"{answer}\n".encode())
            process.stdin.flush()
        process.communicate(timeout=60)
        if process.returncode:
            raise RuntimeError(f"HeadlessMC login exited with {process.returncode}")

    def install(self, player, *version):
        command, env = self._command(player, "launch", "--dry-run", *version)
        with self._output(f"install-{'-'.join(version)}") as log:
            subprocess.run(command, env=env, stdout=log, stderr=subprocess.STDOUT, check=True, timeout=1200)

    def client_jar(self, version):
        for path in (self.work / "minecraft" / "versions").glob("*/*.jar"):
            if version in path.stem.split("-") and path.stat().st_size > 5_000_000:
                with zipfile.ZipFile(path) as jar:
                    if "assets/minecraft/textures/font/ascii.png" in jar.namelist():
                        return path
        raise FileNotFoundError(f"no client jar for {version} was installed")

    def launch(self, player, *version, server=None):
        directory = self.work / "players" / player
        latest = directory / "logs/latest.log"
        if latest.exists():
            latest.replace(directory / "logs/before-restart.log")
        args = ["launch", "--offline", "--no-backup", "--resolution", "1280x720", "--jvm=-Xms256M -Xmx1200M"]
        if server:
            args.append(f"--server={server}")
        command, env = self._command(player, *args, *version)
        with self._output(f"{player}-{int(time.time())}") as log:
            process = subprocess.Popen(command, env=env, cwd=directory, stdin=subprocess.DEVNULL, stdout=log,
                                       stderr=subprocess.STDOUT, start_new_session=True)
        return Game(process, directory)
