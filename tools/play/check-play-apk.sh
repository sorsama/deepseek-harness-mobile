#!/usr/bin/env bash
# Fails when an APK of the Google Play distribution carries anything Google Play's Device and
# Network Abuse policy does not allow: a way for the app to update itself, or native code and a
# runtime it downloads. Usage: tools/play/check-play-apk.sh path/to/app-play-*.apk
#
# The same file is run by CI (.github/workflows/ci.yml) on the debug APK of the `play` flavor.
set -euo pipefail

apk="${1:?usage: check-play-apk.sh <apk>}"
test -f "$apk" || { echo "no such APK: $apk" >&2; exit 2; }

sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [ -z "$sdk" ] && [ -f local.properties ]; then
  sdk="$(sed -n 's/^sdk\.dir=//p' local.properties | tr -d '\r' | sed 's|\\\\|/|g; s|\\:|:|g')"
fi
aapt2="$(find "$sdk/build-tools" \( -name aapt2 -o -name aapt2.exe \) 2>/dev/null | sort -V | tail -n 1)"
test -n "$aapt2" || { echo "aapt2 not found under $sdk/build-tools" >&2; exit 2; }

fail=0
manifest="$("$aapt2" dump xmltree --file AndroidManifest.xml "$apk")"
permissions="$("$aapt2" dump permissions "$apk")"

# Permissions and components that exist only for the in-app updater and the built-in harness.
for needle in \
  REQUEST_INSTALL_PACKAGES \
  UPDATE_PACKAGES_WITHOUT_USER_ACTION \
  HarnessRuntimeService \
  WorkspacesProvider \
  UpdateInstallReceiver \
  AppUpdatedReceiver \
  MANAGE_DOCUMENTS \
  DOCUMENTS_PROVIDER \
  MY_PACKAGE_REPLACED \
  RuntimeDebugActivity; do
  if printf '%s\n%s\n' "$manifest" "$permissions" | grep -q "$needle"; then
    echo "FAIL: the Play APK's manifest mentions $needle" >&2
    fail=1
  fi
done

# The proot binaries the built-in harness runs, and the decompressor for its downloaded layers.
files="$(unzip -l "$apk" | awk '{print $NF}')"
if printf '%s\n' "$files" | grep -Eq 'lib/[^/]+/(libproot|libproot-loader|libzstd-jni)[^/]*\.so'; then
  echo "FAIL: the Play APK contains proot or zstd native libraries:" >&2
  printf '%s\n' "$files" | grep -E 'lib/[^/]+/(libproot|libproot-loader|libzstd-jni)[^/]*\.so' >&2
  fail=1
fi

# Classes of the two removed features. Every dex of the APK is searched for their package names.
tmp="$(mktemp -d)"
trap 'rm -rf "$tmp"' EXIT
unzip -q -o "$apk" 'classes*.dex' -d "$tmp"
for needle in \
  'Lcom/labteto/dshmobile/runtime/HarnessRuntimeController' \
  'Lcom/labteto/dshmobile/runtime/RuntimeInstaller' \
  'Lcom/labteto/dshmobile/runtime/ProotCommand' \
  'Lcom/labteto/dshmobile/update/InAppUpdater' \
  'Lcom/labteto/dshmobile/update/PackageInstallerGateway' \
  'Lcom/labteto/dshmobile/ui/update/'; do
  if grep -aq "$needle" "$tmp"/classes*.dex; then
    echo "FAIL: the Play APK's dex contains $needle" >&2
    fail=1
  fi
done

if [ "$fail" -ne 0 ]; then exit 1; fi
echo "OK: $apk has no updater, no install permissions, no built-in harness runtime."
