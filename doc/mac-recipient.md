# Many Faces for Apple Silicon Mac

Unzip the ZIP, then drag **Many Faces.app** into Applications and open it.
Java, KataGo, and its model are included. No Java or Homebrew installation is needed.

This private test build is not Apple Developer signed or notarized. If macOS blocks
it, follow Apple's Open Anyway procedure in System Settings > Privacy & Security,
only after confirming that the file came directly from Ray. Do not disable Gatekeeper.

Use File > Open SGF to open a game. Use View > Analyze Copy to review it with KataGo,
then Start Auto Analysis in the analysis panel. The first engine startup can take
longer while it prepares the model.

Save the analysis copy with Command+S. The first save suggests a separate
`-analysis.sgf` file. Keep game files in Documents or another writable folder.

KataGo's working files are stored in `~/Library/Caches/many-faces/katago`, outside
the application. On a new board size, use the engine check described in the build
guide before relying on analysis for that size.
