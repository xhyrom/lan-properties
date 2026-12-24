"""A private X display, input for it, and a reader for Minecraft's bitmap font.

Buttons are found by their label instead of by coordinates, so one scenario runs on every
Minecraft version and loader. The glyphs come from the client jar under test.
"""
import os
import shutil
import subprocess
import time
import zipfile

WIDTH, HEIGHT, SCALE = 1280, 720, 2  # SCALE matches guiScale in options.txt
BRIGHT = 0xDC


def tool(name):
    """ImageMagick 7 warns about the old command names, version 6 only has those."""
    return "magick" if name == "convert" and shutil.which("magick") else name


class Font:
    """Glyphs of textures/font/ascii.png as {char: (advance, {(x, y), ...})}."""

    def __init__(self, client_jar):
        with zipfile.ZipFile(client_jar) as jar:
            png = jar.read("assets/minecraft/textures/font/ascii.png")
        rgba = subprocess.run([tool("convert"), "png:-", "-depth", "8", "rgba:-"], input=png, stdout=subprocess.PIPE, check=True).stdout
        size = int((len(rgba) / 4) ** 0.5)
        cell = size // 16
        assert cell == 8, f"unexpected font texture of {size}px"
        self.glyphs = {" ": (4, set())}
        for code in range(33, 127):
            left, top = code % 16 * cell, code // 16 * cell
            pixels = {(x, y) for y in range(cell) for x in range(cell) if rgba[((top + y) * size + left + x) * 4 + 3] > 127}
            self.glyphs[chr(code)] = (max(x for x, _ in pixels) + 2, pixels)

    def layout(self, text):
        """Lit pixels, shadow pixels and width of a line of text."""
        lit, cursor = set(), 0
        for char in text:
            advance, pixels = self.glyphs[char]
            lit |= {(cursor + x, y) for x, y in pixels}
            cursor += advance
        shadow = {(x + 1, y + 1) for x, y in lit} - lit
        return lit, shadow, cursor - 1


def is_text(r, g, b):
    # White, the grey-white of old buttons and fields, and the yellow of old hovered buttons.
    # Some versions draw all of them slightly darker, white is 252 there.
    return r == g >= BRIGHT and (b == r or 0x98 <= b <= 0xA8)


def find(font, rgb, text, width=WIDTH, height=HEIGHT):
    """GUI positions (x, y) of the text's top left corner, from top to bottom."""
    columns = width // SCALE
    lit, shadow, _ = font.layout(text)
    hits = []
    for phase_y in range(SCALE):
        for phase_x in range(SCALE):
            rows = []
            for y in range(phase_y, height, SCALE):
                line = rgb[y * width * 3:(y + 1) * width * 3]
                bits = 0
                for column in range(columns):
                    at = (column * SCALE + phase_x) * 3
                    if line[at] >= BRIGHT and at + 2 < len(line) and is_text(line[at], line[at + 1], line[at + 2]):
                        bits |= 1 << column
                rows.append(bits)
            for y in range(len(rows) - 9):
                match = -1
                for dx, dy in lit:
                    match &= rows[y + dy] >> dx
                    if not match:
                        break
                else:
                    for dx, dy in shadow:
                        match &= ~(rows[y + dy] >> dx)
                    hits += [(x, y) for x in range(columns) if match >> x & 1]
            if hits:
                return sorted(hits, key=lambda hit: (hit[1], hit[0]))
    return hits


class Screen:
    def __init__(self, shots):
        self.shots, self.font, self.count = shots, None, 0
        shots.mkdir(parents=True, exist_ok=True)
        read, write = os.pipe()
        self.server = subprocess.Popen(
            ["Xvfb", "-displayfd", str(write), "-screen", "0", f"{WIDTH}x{HEIGHT}x24", "+extension", "GLX", "-nolisten", "tcp"],
            pass_fds=[write], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        os.close(write)
        with os.fdopen(read) as pipe:
            display = pipe.readline().strip()
        if not display:
            raise RuntimeError("Xvfb did not start")
        # 26.3's SDL backend requests an accelerated GLX visual, unavailable on Xvfb.
        # No Vulkan under Xvfb: drivers without DRI3 crash, so use Mesa's software OpenGL.
        self.env = dict(os.environ, DISPLAY=f":{display}", LIBGL_ALWAYS_SOFTWARE="1",
                        SDL_VIDEO_FORCE_EGL="1", VK_DRIVER_FILES="/nonexistent/vulkan-icd.json",
                        VK_ICD_FILENAMES="/nonexistent/vulkan-icd.json")
        self.env.pop("WAYLAND_DISPLAY", None)

    def close(self):
        self.server.terminate()
        self.server.wait()

    def _xdotool(self, *args):
        return subprocess.run(["xdotool", *map(str, args)], env=self.env, check=True, stdout=subprocess.PIPE, text=True).stdout

    def _capture(self):
        return subprocess.run(["import", "-window", "root", "-depth", "8", "rgb:-"], env=self.env, check=True, stdout=subprocess.PIPE).stdout

    def shot(self, name):
        self.count += 1
        path = self.shots / f"{self.count:02}-{name}.png"
        subprocess.run(["import", "-window", "root", str(path)], env=self.env, check=False)

    def focus(self):
        """There is no window manager, so nobody else hands the keyboard to a new window."""
        self.move(WIDTH // 2, HEIGHT // 2)
        for line in self._xdotool("getmouselocation", "--shell").splitlines():
            if line.startswith("WINDOW="):
                self._xdotool("windowfocus", line[7:])
        time.sleep(0.3)

    def move(self, x, y):
        self._xdotool("mousemove", x, y)

    def click(self, x, y):
        self.move(x, y)
        time.sleep(0.2)
        self._xdotool("click", 1)
        time.sleep(0.4)
        self.move(WIDTH - 10, HEIGHT - 10)  # keep tooltips off the labels
        time.sleep(0.2)

    def key(self, name):
        self._xdotool("key", name)
        time.sleep(0.5)

    def replace_text(self, x, y, text):
        self.click(x, y)
        # 1.12.2 polls the modifier once per frame, a plain "key ctrl+a" is too short for it.
        for _ in range(2):
            for action in (("keydown", "ctrl"), ("keydown", "a"), ("keyup", "a"), ("keyup", "ctrl")):
                self._xdotool(*action)
                time.sleep(0.2)
        self._xdotool("type", "--clearmodifiers", "--delay", 90, text)
        time.sleep(0.5)

    def scroll_down(self):
        self.move(WIDTH // 2 + 1, HEIGHT // 2)
        self.move(WIDTH // 2, HEIGHT // 2)
        time.sleep(0.1)
        self._xdotool("click", "--repeat", 2, "--delay", 60, 5)
        self.move(WIDTH - 10, HEIGHT - 10)
        time.sleep(0.3)

    def find(self, text):
        """Window position of the middle of a label, or None."""
        hits = find(self.font, self._capture(), text)
        if not hits:
            return None
        x, y = hits[0]
        return x * SCALE + self.font.layout(text)[2] * SCALE // 2, y * SCALE + 4 * SCALE

    def wait(self, *texts, timeout=30, last=False, process=None):
        """Wait for any of the labels. Returns (label, x, y) of the topmost one, or the lowest with last."""
        end = time.monotonic() + timeout
        while True:
            if process and process.poll() is not None:
                raise AssertionError(f"game exited with {process.returncode} waiting for {texts}")
            image = self._capture()
            for text in texts:
                hits = find(self.font, image, text)
                if hits:
                    x, y = hits[-1 if last else 0]
                    return text, x * SCALE + self.font.layout(text)[2] * SCALE // 2, y * SCALE + 4 * SCALE
            if time.monotonic() > end:
                self.shot("missing-" + "".join(c for c in texts[0] if c.isalnum()))
                raise AssertionError(f"none of {texts} appeared within {timeout}s")
            time.sleep(0.5)

    def click_text(self, *texts, timeout=30, last=False):
        text, x, y = self.wait(*texts, timeout=timeout, last=last)
        self.click(x, y)
        return text
