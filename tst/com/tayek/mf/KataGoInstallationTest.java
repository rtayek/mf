package com.tayek.mf;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class KataGoInstallationTest {
    @TempDir Path directory;

    @Test void windowsKeepsExistingEngineModelAndCudaSetup() {
        var install = KataGoInstallation.resolve("Windows 11", directory, null);
        assertEquals(directory.resolve("tools/katago/katago.exe"), install.executable());
        assertEquals(directory.resolve("tools/katago/analysis_example.cfg"), install.config());
        assertEquals(directory.resolve("tools/katago/models/kata1-tf3-b10c512-s3203M-d5937M.bin.gz"), install.model());
        assertNotNull(install.cudnnDirectory());
        assertEquals(directory.resolve("tools/katago"), install.workingDirectory());
    }

    @Test void macBundleUsesItsOwnAssetsAndWritableUserCache() {
        Path bundle = directory.resolve("Many Faces.app/Contents/app/katago");
        var install = KataGoInstallation.resolve("Mac OS X", directory, bundle);
        assertEquals(bundle.resolve("katago"), install.executable());
        assertEquals(bundle.resolve("analysis.cfg"), install.config());
        assertEquals(bundle.resolve("models/model.bin.gz"), install.model());
        assertNull(install.cudnnDirectory());
        assertEquals(directory.resolve("Library/Caches/many-faces/katago"), install.workingDirectory());
    }

    @Test void macDeveloperInstallDoesNotUseWindowsExecutableOrCuda() {
        var install = KataGoInstallation.resolve("Mac OS X", directory, null);
        assertEquals(directory.resolve("tools/katago/katago"), install.executable());
        assertNull(install.cudnnDirectory());
    }

    @Test void missingBundleAssetsFailClearlyWithoutFallingBackToLocalFiles() {
        var install = KataGoInstallation.resolve("Mac OS X", directory, directory.resolve("bundle"));
        var error = assertThrows(java.io.IOException.class, install::start);
        assertTrue(error.getMessage().contains("KataGo executable"));
        assertTrue(error.getMessage().contains("bundle"));
        assertFalse(Files.exists(install.workingDirectory()));
    }

    @Test void engineUsesWritableCacheAndPreservesAssetPathsWithSpaces() throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(System.getProperty("os.name").startsWith("Windows"));
        Path bundle = directory.resolve("Many Faces.app/Contents/app/katago");
        var install = KataGoInstallation.resolve("Mac OS X", directory, bundle);
        Files.createDirectories(install.model().getParent());
        Files.writeString(install.config(), "reportAnalysisWinratesAs = BLACK\n");
        Files.writeString(install.model(), "test fixture");
        Files.writeString(install.executable(), """
                #!/bin/sh
                pwd > working-directory.txt
                printf '%s\\n' "$@" > arguments.txt
                while IFS= read -r query; do
                    id=$(printf '%s' "$query" | cut -d '"' -f 4)
                    printf '{"id":"%s","turnNumber":0,"isDuringSearch":false,"rootInfo":{"currentPlayer":"B","visits":10,"winrate":0.5,"scoreLead":0.0},"moveInfos":[]}\\n' "$id"
                done
                """);
        assertTrue(install.executable().toFile().setExecutable(true));
        GameController game = new GameController();
        game.newGoGame(19);
        try (KataGoAdapter engine = install.start()) {
            assertEquals(10, engine.analyze(game, 7.5, 10).get(10, java.util.concurrent.TimeUnit.SECONDS).visits());
        }
        assertEquals(install.workingDirectory().toRealPath().toString(),
                Files.readString(install.workingDirectory().resolve("working-directory.txt")).strip());
        assertEquals(java.util.List.of("analysis", "-config", install.config().toString(), "-model", install.model().toString()),
                Files.readAllLines(install.workingDirectory().resolve("arguments.txt")));
        assertFalse(Files.exists(bundle.resolve("working-directory.txt")));
    }
}
