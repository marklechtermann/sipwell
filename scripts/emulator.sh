#!/usr/bin/env bash
# Builds the app and shows it in an Android emulator (Linux x86_64, also WSL2 with WSLg).
#
#   scripts/emulator.sh            check, prepare what is missing, start the emulator, build, install, launch
#   scripts/emulator.sh --check    only check the system; changes nothing
#   scripts/emulator.sh -- ARGS    pass ARGS to the emulator, for example: -- -gpu swiftshader_indirect
#
# System packages and the kvm group need sudo: the script names the command, but never runs it. The Android SDK
# goes to ANDROID_HOME (default ~/Android/Sdk) and needs several GB; sdkmanager asks you to accept its licences.
set -euo pipefail

root="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"

app_id="com.marklechtermann.sipwell"
avd="sipwell"
device="pixel_7"
image="system-images;android-37.2;google_apis;x86_64"
packages=("platform-tools" "emulator" "platforms;android-37.2" "$image")
tools_zip="commandlinetools-linux-17093898_latest.zip"
tools_sha1="004febf4fc1c08a429c3a8bb9811ce5b48c69652"
boot_timeout=300

export ANDROID_HOME="${ANDROID_HOME:-$HOME/Android/Sdk}"
sdkmanager="$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager"
avdmanager="$ANDROID_HOME/cmdline-tools/latest/bin/avdmanager"
adb="$ANDROID_HOME/platform-tools/adb"
emulator="$ANDROID_HOME/emulator/emulator"
log="$root/build/emulator.log"

problems=0
step() { printf '\n==> %s\n' "$*"; }
ok() { printf '  ok       %s\n' "$*"; }
todo() { printf '  missing  %s\n' "$*"; }
problem() {
  printf '  PROBLEM  %s\n           %s\n' "$1" "$2"
  problems=$((problems + 1))
}
die() {
  echo "emulator.sh: $*" >&2
  exit 1
}

# "platforms;android-37.2" is installed in platforms/android-37.2
installed() { [ -f "$ANDROID_HOME/${1//;//}/package.xml" ]; }

avd_exists() { [ -x "$emulator" ] && "$emulator" -list-avds 2>/dev/null | grep -qx "$avd"; }

check_system() {
  step "Checking the system"

  if [ "$(uname -sm)" = "Linux x86_64" ]; then
    ok "Linux x86_64"
  else
    problem "$(uname -sm) is not supported" "This script needs Linux on x86_64."
  fi

  local java_version=""
  if command -v javac >/dev/null; then
    java_version="$(javac -version 2>&1 | sed -n 's|^javac \([0-9][0-9]*\).*|\1|p')"
  fi
  if [ "${java_version:-0}" -ge 17 ]; then
    ok "JDK $java_version"
  else
    problem "JDK 17 or newer not found" "sudo apt install openjdk-25-jdk"
  fi

  local tool
  for tool in curl unzip; do
    if command -v "$tool" >/dev/null; then
      ok "$tool"
    else
      problem "$tool not found" "sudo apt install $tool"
    fi
  done

  # Read first: grep -q would close the pipe early, which pipefail reports as an error.
  local libraries
  libraries="$(PATH="$PATH:/sbin:/usr/sbin" ldconfig -p)"
  if grep -q 'libxcb-cursor\.so\.0' <<<"$libraries"; then
    ok "libxcb-cursor0"
  else
    problem "libxcb-cursor0 not found (needed for the emulator window)" "sudo apt install libxcb-cursor0"
  fi

  if [ ! -e /dev/kvm ]; then
    problem "/dev/kvm does not exist" "Turn on virtualization in the BIOS; in WSL2 also nested virtualization."
  elif [ -r /dev/kvm ] && [ -w /dev/kvm ]; then
    ok "KVM"
  elif id -nG "$(id -un)" | grep -qw kvm; then
    problem "The kvm group is not active in this session yet" \
      "Log in again. In WSL: run 'wsl --shutdown' in PowerShell, which ends everything running in WSL."
  else
    problem "No access to /dev/kvm" "sudo usermod -aG kvm $(id -un)   (then log in again)"
  fi

  if [ -n "${DISPLAY:-}" ]; then
    ok "Display $DISPLAY"
  else
    problem "DISPLAY is not set" "Run this in a graphical session, or in WSL2 with WSLg."
  fi
}

check_sdk() {
  step "Checking the Android SDK in $ANDROID_HOME"
  local package
  if [ -x "$sdkmanager" ]; then ok "command-line tools"; else todo "command-line tools"; fi
  for package in "${packages[@]}"; do
    if installed "$package"; then ok "$package"; else todo "$package"; fi
  done
  if avd_exists; then ok "virtual device $avd"; else todo "virtual device $avd"; fi
}

prepare_sdk() {
  if [ ! -x "$sdkmanager" ]; then
    step "Downloading the Android command-line tools"
    [ ! -e "$ANDROID_HOME/cmdline-tools/latest" ] ||
      die "$ANDROID_HOME/cmdline-tools/latest exists but holds no sdkmanager; please look at it first"
    tmp="$(mktemp -d)"
    trap 'rm -rf "$tmp"' EXIT
    curl -f --progress-bar -o "$tmp/tools.zip" "https://dl.google.com/android/repository/$tools_zip"
    echo "$tools_sha1  $tmp/tools.zip" | sha1sum --check --quiet || die "the download is damaged"
    unzip -q "$tmp/tools.zip" -d "$tmp"
    mkdir -p "$ANDROID_HOME/cmdline-tools"
    mv "$tmp/cmdline-tools" "$ANDROID_HOME/cmdline-tools/latest"
  fi

  local package missing=()
  for package in "${packages[@]}"; do
    installed "$package" || missing+=("$package")
  done
  if [ "${#missing[@]}" -gt 0 ]; then
    step "Installing SDK packages: ${missing[*]}"
    "$sdkmanager" --sdk_root="$ANDROID_HOME" "${missing[@]}"
    for package in "${missing[@]}"; do
      installed "$package" || die "$package was not installed (licence not accepted?)"
    done
  fi

  if ! avd_exists; then
    step "Creating the virtual device $avd"
    "$avdmanager" create avd --name "$avd" --package "$image" --device "$device" </dev/null
  fi
}

# The serial of our virtual device if it is running, else nothing. Other devices are left alone.
find_serial() {
  local serial name
  while read -r serial; do
    name="$("$adb" -s "$serial" emu avd name 2>/dev/null </dev/null | head -n 1 | tr -d '\r')" || true
    if [ "$name" = "$avd" ]; then
      echo "$serial"
      return
    fi
  done < <("$adb" devices | sed -n 's|^\(emulator-[0-9]*\)[[:space:]].*|\1|p')
}

emulator_pid=""
start_emulator() {
  "$adb" start-server >/dev/null 2>&1 || die "adb does not start"
  if [ -n "$(find_serial)" ]; then
    step "The emulator is already running"
    return
  fi
  step "Starting the emulator (log: $log)"
  mkdir -p "$(dirname "$log")"
  # setsid: the emulator stays open when this script or its terminal ends.
  setsid "$emulator" -avd "$avd" "$@" >"$log" 2>&1 </dev/null &
  emulator_pid=$!
}

wait_for_boot() {
  step "Waiting for Android to boot (the first start takes longer)"
  local end=$((SECONDS + boot_timeout))
  while [ "$SECONDS" -lt "$end" ]; do
    if [ -n "$emulator_pid" ] && ! kill -0 "$emulator_pid" 2>/dev/null; then
      tail -n 20 "$log" >&2
      die "the emulator has stopped, see $log"
    fi
    serial="$(find_serial)"
    if [ -n "$serial" ] &&
      [ "$("$adb" -s "$serial" shell getprop sys.boot_completed 2>/dev/null </dev/null | tr -d '\r')" = 1 ]; then
      ok "$serial"
      return
    fi
    sleep 2
  done
  die "Android did not boot within $boot_timeout seconds, see $log"
}

check_only=false
case "${1:-}" in
  "") ;;
  --check) check_only=true ;;
  --) shift ;;
  -h | --help)
    sed -n '2,/^set /{/^#/s|^# \{0,1\}||p}' "${BASH_SOURCE[0]}"
    exit 0
    ;;
  *) die "unknown argument $1, see --help" ;;
esac

check_system
check_sdk
if [ "$problems" -gt 0 ]; then
  printf '\n%s problem(s) to solve first, see above.\n' "$problems"
  exit 1
fi
if "$check_only"; then exit 0; fi

prepare_sdk
start_emulator "$@"

step "Building the app"
(cd "$root" && ./gradlew assembleDebug)

wait_for_boot

step "Installing and launching Sipwell"
"$adb" -s "$serial" install -r "$root/app/build/outputs/apk/debug/app-debug.apk"
"$adb" -s "$serial" shell am start -n "$app_id/.MainActivity"
printf '\nSipwell is running in the emulator.\n'
