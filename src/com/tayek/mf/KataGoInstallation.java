package com.tayek.mf;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

record KataGoInstallation(Path executable, Path config, Path model, Path cudnnDirectory, Path workingDirectory) {
    static KataGoInstallation locate() {
        String bundle = System.getProperty("mf.katago.home");
        return resolve(System.getProperty("os.name"), Path.of(System.getProperty("user.home")),
                bundle == null ? null : Path.of(bundle));
    }

    static KataGoInstallation resolve(String os, Path userHome, Path bundle) {
        boolean windows = os.toLowerCase(Locale.ROOT).startsWith("windows");
        boolean mac = os.toLowerCase(Locale.ROOT).startsWith("mac");
        Path home = bundle == null ? userHome.resolve("tools/katago") : bundle;
        Path config = home.resolve(bundle == null ? "analysis_example.cfg" : "analysis.cfg");
        Path model = home.resolve(bundle == null
                ? "models/kata1-tf3-b10c512-s3203M-d5937M.bin.gz" : "models/model.bin.gz");
        Path cache = windows ? home : mac ? userHome.resolve("Library/Caches/many-faces/katago")
                : userHome.resolve(".cache/many-faces/katago");
        return new KataGoInstallation(home.resolve(windows ? "katago.exe" : "katago"), config, model,
                windows ? Path.of("C:/Program Files/NVIDIA/CUDNN/v9.28/bin/13.5/x64") : null, cache);
    }

    KataGoAdapter start() throws IOException {
        validate();
        Files.createDirectories(workingDirectory);
        return new KataGoAdapter(executable, config, model, cudnnDirectory, workingDirectory);
    }

    void validate() throws IOException {
        requireFile(executable, "KataGo executable");
        requireFile(config, "KataGo analysis configuration");
        requireFile(model, "KataGo model");
        if (!Files.isExecutable(executable)) throw new IOException("KataGo is not executable: " + executable);
    }

    private static void requireFile(Path file, String description) throws IOException {
        if (!Files.isRegularFile(file) || !Files.isReadable(file))
            throw new IOException(description + " is missing or unreadable: " + file);
    }
}
