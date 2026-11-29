#!/usr/bin/env bash
set -euo pipefail

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
cd "$SCRIPT_DIR"

PACKAGE_NAME="com.example.foodomer"
MAIN_ACTIVITY="com.example.foodomer/.MainActivity"
APK_PATH="$SCRIPT_DIR/app/build/outputs/apk/release/app-release.apk"

CLEAN_BUILD=false
BUILD_ONLY=false
NO_LAUNCH=false
DEVICE_SERIAL=""

usage() {
    cat <<'EOF'
Usage: ./release.sh [options]

Build and install the Foodomer release APK.

Options:
  --clean                Run 'clean assembleRelease' before installing
  -s, --serial <id>      Target a specific adb device/emulator serial
  --build-only           Build the release APK without installing or launching
  --no-launch            Install the release APK without launching MainActivity
  -h, --help             Show this help message

Signing configuration:
  If keystore.properties exists in the repository root (or KEYSTORE_FILE,
  KEYSTORE_PASSWORD, KEY_ALIAS, and KEY_PASSWORD are set in the environment),
  the release APK is signed with that release keystore.
  Otherwise, it falls back to the local Android debug keystore for testing.

Example keystore.properties:
  storeFile=release.jks
  storePassword=your_store_password
  keyAlias=foodomer
  keyPassword=your_key_password
EOF
}

while [[ $# -gt 0 ]]; do
    case "$1" in
        --clean)
            CLEAN_BUILD=true
            shift
            ;;
        -s|--serial)
            if [[ $# -lt 2 ]]; then
                echo "Error: $1 requires a device serial argument." >&2
                exit 1
            fi
            DEVICE_SERIAL="$2"
            shift 2
            ;;
        --build-only)
            BUILD_ONLY=true
            shift
            ;;
        --no-launch)
            NO_LAUNCH=true
            shift
            ;;
        -h|--help)
            usage
            exit 0
            ;;
        *)
            echo "Unknown option: $1" >&2
            usage >&2
            exit 1
            ;;
    esac
done

resolve_adb() {
    if command -v adb >/dev/null 2>&1; then
        command -v adb
        return 0
    fi
    local sdk_dir="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-$HOME/Android/Sdk}}"
    if [[ -x "$sdk_dir/platform-tools/adb" ]]; then
        echo "$sdk_dir/platform-tools/adb"
        return 0
    fi
    return 1
}

echo "----------------------------------------"
echo "1. Checking signing configuration..."
echo "----------------------------------------"
if [[ -f "$SCRIPT_DIR/keystore.properties" ]]; then
    echo "Using release signing config from keystore.properties."
elif [[ -n "${KEYSTORE_FILE:-}" && -n "${KEYSTORE_PASSWORD:-}" && -n "${KEY_ALIAS:-}" && -n "${KEY_PASSWORD:-}" ]]; then
    echo "Using release signing config from environment variables."
else
    echo "No release keystore configured; falling back to local debug keystore."
fi

echo "----------------------------------------"
echo "2. Building release APK..."
echo "----------------------------------------"
GRADLE_TASKS=("assembleRelease" "--no-daemon")
if [[ "$CLEAN_BUILD" == true ]]; then
    GRADLE_TASKS=("clean" "${GRADLE_TASKS[@]}")
fi

bash "$SCRIPT_DIR/gradlew" "${GRADLE_TASKS[@]}"

if [[ ! -f "$APK_PATH" ]]; then
    echo "Error: Release APK not found at $APK_PATH" >&2
    exit 1
fi

APK_SIZE="$(du -h "$APK_PATH" | cut -f1)"
echo "Built release APK: $APK_PATH ($APK_SIZE)"

if [[ "$BUILD_ONLY" == true ]]; then
    echo "----------------------------------------"
    echo "Build complete (--build-only)."
    echo "----------------------------------------"
    exit 0
fi

ADB_BIN="$(resolve_adb || true)"
if [[ -z "$ADB_BIN" ]]; then
    echo "Error: 'adb' not found in PATH or \$ANDROID_HOME/platform-tools." >&2
    exit 1
fi

echo "----------------------------------------"
echo "3. Checking connected Android devices..."
echo "----------------------------------------"
mapfile -t ONLINE_DEVICES < <("$ADB_BIN" devices | awk 'NR>1 && $2 == "device" { print $1 }')

if [[ -n "$DEVICE_SERIAL" ]]; then
    if ! printf '%s\n' "${ONLINE_DEVICES[@]}" | grep -Fxq "$DEVICE_SERIAL"; then
        echo "Error: Device '$DEVICE_SERIAL' is not online." >&2
        "$ADB_BIN" devices >&2
        exit 1
    fi
else
    if [[ ${#ONLINE_DEVICES[@]} -eq 0 ]]; then
        echo "Error: No online Android device or emulator found." >&2
        echo "Connect a device with USB debugging enabled or start an emulator, then re-run." >&2
        exit 1
    elif [[ ${#ONLINE_DEVICES[@]} -gt 1 ]]; then
        echo "Error: Multiple devices connected. Re-run with -s <serial>:" >&2
        printf '  %s\n' "${ONLINE_DEVICES[@]}" >&2
        exit 1
    fi
    DEVICE_SERIAL="${ONLINE_DEVICES[0]}"
fi

echo "Target device: $DEVICE_SERIAL"

echo "----------------------------------------"
echo "4. Installing release APK..."
echo "----------------------------------------"
if ! "$ADB_BIN" -s "$DEVICE_SERIAL" install -r "$APK_PATH"; then
    echo "" >&2
    echo "Install failed. If an existing build with a different signing key is installed, run:" >&2
    echo "  $ADB_BIN -s $DEVICE_SERIAL uninstall $PACKAGE_NAME" >&2
    exit 1
fi

if [[ "$NO_LAUNCH" == true ]]; then
    echo "----------------------------------------"
    echo "Release APK installed (--no-launch)."
    echo "----------------------------------------"
    exit 0
fi

echo "----------------------------------------"
echo "5. Launching Foodomer..."
echo "----------------------------------------"
"$ADB_BIN" -s "$DEVICE_SERIAL" shell am start -n "$MAIN_ACTIVITY"

echo "----------------------------------------"
echo "Release build installed and launched!"
echo "----------------------------------------"
