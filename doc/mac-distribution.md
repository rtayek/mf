# Deliver Many Faces to an Apple Silicon Mac

The output is a ZIP containing `Many Faces.app`, Java 25, matching Mac JavaFX,
KataGo's ARM64 Metal executable and native libraries, and Ray's existing model.
The recipient needs neither Java nor Homebrew. The package uses ordinary
`installDist` output, not Shadow.

## Build on GitHub from Windows

Commit and push this change, then open the repository's **Actions** tab. Select
**Build Mac delivery**, choose **Run workflow**, leave the branch as `master`,
and start it. The workflow is manual: ordinary pushes do not start Mac builds.
It uses GitHub's standard `macos-15` ARM64 runner, with read-only repository access,
and does not create a release or publish anything to a release page.

The workflow installs ARM64 Java 25 and builder tools, downloads this fixed model
from KataGo's upstream training site, and checks the SHA-256 before bundling it:

```text
kata1-tf3-b10c512-s3203M-d5937M.bin.gz
c04db4a503721d948bb720324f3cbdac6088cc9eb243632f020e4b6846f58995
```

This is the same named model Ray has in `~/tools/katago/models`. There is no need
to commit or upload the model to Git. A different or damaged download fails the
build rather than silently selecting another model.

When the workflow finishes, open its run and download the
**many-faces-mac-arm64** artifact. Extract that artifact ZIP. Inside are:

```text
many-faces-mac-arm64.zip
many-faces-mac-arm64.zip.sha256
```

Send the inner ZIP to your friend. The checksum is optional for checking the
transfer. Build/test reports are available in the separate **mac-build-checks**
artifact. Artifacts expire after 14 days; keep a downloaded copy.

The hosted runner builds and tests the Java code, relocates native dependencies,
checks ARM64 architectures, invokes the bundled Java and `katago version`, and
verifies the private app's code signatures. Standard hosted Mac VMs should not be
relied on to exercise Metal GPU analysis. The workflow therefore deliberately uses
`--startup-only` and labels that limit in its summary and package notices. A green
workflow does not establish that the GUI or GPU analysis works on the recipient Mac.

## First recipient test

Have your friend confirm Apple Silicon and the macOS version under Apple menu >
About This Mac. This package is built on macOS 15; use macOS 15 or newer for the
first test, subject to the bundled dependencies' requirements.

Unzip the inner ZIP, drag `Many Faces.app` into Applications, and open it. This is
a private test build without Developer ID signing or Apple notarization. If macOS
blocks it, follow Apple's per-app Open Anyway instructions in Privacy & Security
after verifying the source. Do not disable Gatekeeper.

Test opening an SGF, View > Analyze Copy, Start Auto Analysis, navigation to several
positions, saving the analysis copy, and reopening it to see the saved analysis.
Initial engine startup may take longer while Metal prepares the model. If this
fails, retain the workflow logs and report the exact message. Do not call the
package validated for delivery until the real Mac tests pass.

## Build locally on a Mac instead

Use an Apple Silicon Mac, an ARM64 JDK 25, Homebrew, and Apple's command-line tools.
On the builder only:

```sh
brew install katago dylibbundler
export JAVA_HOME=$(/usr/libexec/java_home -v 25)
sh scripts/download-katago-model.sh "$HOME/Downloads/mf-model"
sh scripts/package-mac.sh "$HOME/Downloads/mf-model/kata1-tf3-b10c512-s3203M-d5937M.bin.gz"
```

Unlike the hosted workflow, this command requires an actual 19x19 analysis to pass
before creating the ZIP. It writes `build/mac-distribution/many-faces-mac-arm64.zip`
and a `.sha256` file. It refuses to replace an existing package: move the previous
ZIP and `.app` aside before rebuilding. Staging files stay under
`build/mac-package.*`. Models and generated files belong outside Git.

Homebrew provides the Metal KataGo build. `dylibbundler` relocates its dependent
native libraries. The package includes available license notices, builder versions,
model SHA-256, and validation status under `Contents/app/notices`. Public releases
should additionally use Developer ID signing and notarization on the Mac.

The launcher sets `mf.katago.home` to the bundled files. KataGo writes working files
under `~/Library/Caches/many-faces/katago`, not into the installed app. Windows
continues to use Ray's existing `~/tools/katago` and CUDA setup.

Homebrew's engine can have different board-size limits from Ray's custom
large-board build. To check 25x25 separately on a physical Mac:

```sh
app="$PWD/build/mac-distribution/Many Faces.app"
"$app/Contents/runtime/Contents/Home/bin/java" \
    "-Dmf.katago.home=$app/Contents/app/katago" \
    -cp "$app/Contents/app/*" com.tayek.mf.KataGoCheck 25
```

References: [jpackage](https://docs.oracle.com/en/java/javase/25/docs/specs/man/jpackage.html),
[KataGo](https://github.com/lightvector/KataGo),
[Homebrew formula](https://github.com/Homebrew/homebrew-core/blob/HEAD/Formula/k/katago.rb),
[dylibbundler](https://github.com/auriamg/macdylibbundler),
[GitHub runners](https://docs.github.com/en/actions/reference/runners/github-hosted-runners).
