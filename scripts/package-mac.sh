#!/bin/sh
set -eu

fail() { printf '%s\n' "$*" >&2; exit 1; }

if [ "${1-}" = '--help' ]; then
    printf '%s\n' \
        'Usage: sh scripts/package-mac.sh [--startup-only] /absolute/path/to/model.bin.gz' \
        'Run on an Apple Silicon Mac with an ARM64 JDK 25 and Homebrew installed.' \
        'Builder tools: brew install katago dylibbundler' \
        'Produces build/mac-distribution/many-faces-mac-arm64.zip.' \
        'The recipient needs neither Java nor Homebrew.'
    exit 0
fi

startupOnly=false
if [ "${1-}" = '--startup-only' ]; then
    startupOnly=true
    shift
fi
[ "$#" -eq 1 ] || fail 'Specify the model file; use --help for instructions.'
[ "$(uname -s)" = Darwin ] || fail 'Build the Mac application on macOS.'
[ "$(uname -m)" = arm64 ] || fail 'Build using a native Apple Silicon terminal, without Rosetta.'
[ -f "$1" ] || fail "Model file not found: $1"
model=$(cd "$(dirname "$1")" && pwd)/$(basename "$1")
gzip -t "$model" || fail 'The model is not a valid gzip file.'
projectDir=$(CDPATH= cd -P "$(dirname "$0")/.." && pwd)
cd "$projectDir"

javaHome=${JAVA_HOME:-$(/usr/libexec/java_home -v 25)}
[ -x "$javaHome/bin/jpackage" ] || fail 'JAVA_HOME must point to an ARM64 JDK 25 containing jpackage.'
javaInfo=$("$javaHome/bin/java" -XshowSettings:properties -version 2>&1)
printf '%s\n' "$javaInfo" | grep -Eq 'java.specification.version = 25$' || fail 'Use JDK 25 for this build.'
printf '%s\n' "$javaInfo" | grep -Eq 'os.arch = (aarch64|arm64)$' || fail 'Use an ARM64 JDK, not an Intel JDK.'
export JAVA_HOME="$javaHome"
for tool in brew dylibbundler otool lipo codesign ditto shasum; do
    command -v "$tool" >/dev/null 2>&1 || fail "Missing builder tool: $tool (see doc/mac-distribution.md)."
done
katagoPrefix=$(brew --prefix katago)
engine=$katagoPrefix/bin/katago
[ -x "$engine" ] || fail 'Install KataGo on the builder: brew install katago'
lipo "$engine" -verify_arch arm64

outputDir=$projectDir/build/mac-distribution
app=$outputDir/Many\ Faces.app
archive=$outputDir/many-faces-mac-arm64.zip
[ ! -e "$app" ] && [ ! -e "$archive" ] || fail 'Previous package exists in build/mac-distribution; move it aside before rebuilding.'

sh ./gradlew --no-daemon test installDist
mkdir -p "$outputDir"
workDir=$(mktemp -d "$projectDir/build/mac-package.XXXXXX")
input=$workDir/input
mkdir -p "$input/katago/models" "$input/notices"
cp build/install/mf/lib/*.jar "$input/"
[ -f "$input/mf.jar" ] || fail 'Expected build/install/mf/lib/mf.jar from installDist.'
cp "$engine" "$input/katago/katago"
chmod u+w,ugo+x "$input/katago/katago"
cp "$model" "$input/katago/models/model.bin.gz"
cp config/katago-mac-analysis.cfg "$input/katago/analysis.cfg"
cp doc/mac-recipient.md "$input/Read-me.md"
cp LICENSE "$input/LICENSE"
cp README.md "$input/Project-readme.md"

brew list --versions katago > "$input/notices/build-versions.txt"
printf 'Model: %s\n' "${model##*/}" >> "$input/notices/build-versions.txt"
printf 'macOS %s\n' "$(sw_vers -productVersion)" >> "$input/notices/build-versions.txt"
"$javaHome/bin/java" -version 2>> "$input/notices/build-versions.txt"
shasum -a 256 "$input/katago/models/model.bin.gz" > "$input/notices/model-sha256.txt"
if [ "$startupOnly" = true ]; then
    printf '%s\n' 'Startup-only build: full Metal analysis and GUI require testing on the recipient Mac.' > "$input/notices/validation.txt"
else
    printf '%s\n' 'Build includes a 19x19 engine analysis check. GUI still requires testing on the recipient Mac.' > "$input/notices/validation.txt"
fi
for formula in katago $(brew deps --installed katago); do
    prefix=$(brew --prefix "$formula")
    mkdir -p "$input/notices/$formula"
    for notice in "$prefix"/LICENSE* "$prefix"/COPYING* "$prefix"/NOTICE*; do
        [ ! -f "$notice" ] || cp "$notice" "$input/notices/$formula/"
    done
    brew info --json=v2 "$formula" > "$input/notices/$formula/homebrew.json"
done

dylibbundler -b -cd -x "$input/katago/katago" \
    -d "$input/katago/lib" -p '@executable_path/lib/' -i /System/Library -i /usr/lib < /dev/null
for binary in "$input/katago/katago" "$input/katago/lib/"*.dylib; do
    [ -f "$binary" ] || continue
    lipo "$binary" -verify_arch arm64
    dependencies=$(otool -L "$binary")
    if printf '%s\n' "$dependencies" | sed '1d' | grep -Eq '^[[:space:]]+(/opt/homebrew/|/usr/local/|/Users/|/private/|/tmp/)'; then
        fail "Nonportable library dependency remains in $binary"
    fi
    codesign --force --sign - "$binary"
done

"$javaHome/bin/jpackage" --type app-image --name 'Many Faces' \
    --app-version 1.0 --vendor 'Ray Tayek' \
    --input "$input" --dest "$outputDir" \
    --main-jar mf.jar --main-class com.tayek.mf.MfLauncher \
    --add-modules java.se,jdk.unsupported \
    --jlink-options '--strip-debug --no-man-pages --no-header-files' \
    --java-options '--enable-native-access=ALL-UNNAMED' \
    --java-options '-Dmf.katago.home=$APPDIR/katago' \
    --mac-package-identifier com.tayek.mf

bundledJava=$app/Contents/runtime/Contents/Home/bin/java
[ -x "$bundledJava" ] || fail 'The packaged Java runtime is missing its java launcher.'
if [ "$startupOnly" = true ]; then
    "$bundledJava" --enable-native-access=ALL-UNNAMED \
        "-Dmf.katago.home=$app/Contents/app/katago" \
        -cp "$app/Contents/app/*" com.tayek.mf.KataGoCheck --startup-only
else
    "$bundledJava" --enable-native-access=ALL-UNNAMED \
        "-Dmf.katago.home=$app/Contents/app/katago" \
        -cp "$app/Contents/app/*" com.tayek.mf.KataGoCheck
fi
codesign --force --sign - "$app"
codesign --verify --deep --strict "$app"
ditto -c -k --sequesterRsrc --keepParent "$app" "$archive"
shasum -a 256 "$archive" > "$archive.sha256"
printf '\nPackage built (startup-only=%s):\n%s\n' "$startupOnly" "$archive"
printf '%s\n' 'Before sending: launch the app on a Mac without Homebrew dependencies, open an SGF, analyze, save, and reopen.'
