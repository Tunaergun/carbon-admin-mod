#!/usr/bin/env python3
"""Eski sablon dosyalarini temizler, ikonu kopyalar, Gradle offline build calistirir ve v3.5.1 JAR'i dogrular."""

from __future__ import annotations

import json
import os
import shutil
import subprocess
import zipfile
from pathlib import Path

SCRIPT_DIR = Path(__file__).resolve().parent
PROJECT_DIR = SCRIPT_DIR.parent
MOD_DIR = PROJECT_DIR / "mod-project"
JDK_HOME = PROJECT_DIR / ".jdk25"
GRADLE_HOME = PROJECT_DIR / ".gradle-cache"
DIST_DIR = PROJECT_DIR


def clean_template_leftovers() -> None:
    to_remove = [
        MOD_DIR / "src" / "main" / "java" / "com" / "example",
        MOD_DIR / "src" / "client" / "java" / "com" / "example",
        MOD_DIR / "src" / "main" / "resources" / "assets" / "modid",
        MOD_DIR / "src" / "main" / "resources" / "modid.mixins.json",
        MOD_DIR / "src" / "client" / "resources" / "modid.client.mixins.json",
        MOD_DIR / "build",
    ]
    for p in to_remove:
        if p.is_dir():
            shutil.rmtree(p)
        elif p.is_file():
            p.unlink()

    icon_dest = MOD_DIR / "src" / "main" / "resources" / "assets" / "carbonadmin" / "icon.png"
    icon_dest.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(SCRIPT_DIR / "generated_icon.png", icon_dest)


def run_gradle_build() -> Path:
    java_exe = JDK_HOME / "bin" / "java.exe"
    wrapper_jar = MOD_DIR / "gradle" / "wrapper" / "gradle-wrapper.jar"

    env = os.environ.copy()
    env["JAVA_HOME"] = str(JDK_HOME)
    env["GRADLE_USER_HOME"] = str(GRADLE_HOME)
    env["PATH"] = f"{JDK_HOME / 'bin'};{env.get('PATH', '')}"

    cmd = [
        str(java_exe),
        "-Xmx768m",
        f"-Dorg.gradle.java.home={JDK_HOME}",
        "-Dorg.gradle.appname=gradlew",
        "-classpath",
        str(wrapper_jar),
        "org.gradle.wrapper.GradleWrapperMain",
        "build",
        "--offline",
        "--no-daemon",
        "--stacktrace",
    ]
    subprocess.run(cmd, cwd=str(MOD_DIR), env=env, check=True)

    libs = MOD_DIR / "build" / "libs"
    jars = [j for j in libs.glob("*.jar") if not j.name.endswith("-sources.jar")]
    if not jars:
        raise RuntimeError(f"Derlenen JAR bulunamadi: {list(libs.glob('*'))}")

    DIST_DIR.mkdir(parents=True, exist_ok=True)
    for old_name in ("carbon-admin-mod-1.0.0+26.4.jar", "carbon-admin-mod-2.0.0+26.4.jar", "carbon-admin-mod-3.0.0+26.4.jar", "carbon-admin-mod-3.1.0+26.4.jar", "carbon-admin-mod-3.2.0+26.4.jar", "carbon-admin-mod-3.3.0+26.4.jar", "carbon-admin-mod-3.4.0+26.4.jar", "carbon-admin-mod-3.5.0+26.4.jar"):
        old_jar = DIST_DIR / old_name
        if old_jar.exists():
            old_jar.unlink()

    final_jar = DIST_DIR / "carbon-admin-mod-3.5.1+26.4.jar"
    shutil.copy2(jars[0], final_jar)
    return final_jar


def verify_jar(jar_path: Path) -> None:
    required_entries = [
        "fabric.mod.json",
        "carbonadmin.client.mixins.json",
        "assets/carbonadmin/icon.png",
        "assets/carbonadmin/lang/tr_tr.json",
        "assets/carbonadmin/lang/en_us.json",
        "com/carbon/admin/CarbonAdminMod.class",
        "com/carbon/admin/CarbonSharedConfig.class",
        "com/carbon/admin/CarbonBuilder.class",
        "com/carbon/admin/CarbonSandboxWeapons.class",
        "com/carbon/admin/CarbonStructureFinder.class",
        "com/carbon/admin/client/CarbonAdminClient.class",
        "com/carbon/admin/client/CarbonState.class",
        "com/carbon/admin/client/CarbonOreScanner.class",
        "com/carbon/admin/client/CarbonTheme.class",
        "com/carbon/admin/client/CarbonConfigManager.class",
        "com/carbon/admin/client/CarbonWorldOverlay3D.class",
        "com/carbon/admin/client/CarbonHudOverlay.class",
        "com/carbon/admin/client/CarbonMinimapRenderer.class",
        "com/carbon/admin/client/CyberWidgets.class",
        "com/carbon/admin/client/CarbonHudEditorScreen.class",
        "com/carbon/admin/client/CarbonAdminScreen.class",
        "com/carbon/admin/client/mixin/LightmapFullbrightMixin.class",
        "com/carbon/admin/client/mixin/EntityGlowMixin.class",
        "com/carbon/admin/client/mixin/CameraZoomFreecamMixin.class",
        "com/carbon/admin/client/mixin/MouseHandlerZoomFreecamMixin.class",
        "com/carbon/admin/client/mixin/KeyboardInputFreecamMixin.class",
        "com/carbon/admin/client/mixin/XrayOreFilterMixin.class",
    ]
    with zipfile.ZipFile(jar_path, "r") as zf:
        names = set(zf.namelist())
        for req in required_entries:
            assert req in names, f"JAR icinde eksik dosya: {req}"
        fmod = json.loads(zf.read("fabric.mod.json").decode("utf-8"))
        assert fmod["version"] == "3.5.1", f"Versiyon expand edilmemis: {fmod['version']}"
        assert fmod["id"] == "carbonadmin"


def main() -> None:
    clean_template_leftovers()
    final_jar = run_gradle_build()
    verify_jar(final_jar)
    print("=== CARBON ADMIN MOD DERLEME & DOGRULAMA BASARILI ===")
    for f in sorted(DIST_DIR.iterdir()):
        print(f" - {f.name} ({f.stat().st_size:,} bayt)")


if __name__ == "__main__":
    main()
