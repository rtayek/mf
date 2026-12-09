package com.tayek.mf;

import java.util.concurrent.TimeUnit;

public final class KataGoCheck {
    public static void main(String[] args) throws Exception {
        if (args.length == 1 && args[0].equals("--startup-only")) {
            KataGoInstallation install = KataGoInstallation.locate();
            install.validate();
            Process process = new ProcessBuilder(install.executable().toAbsolutePath().toString(), "version")
                    .inheritIO().start();
            if (!process.waitFor(30, TimeUnit.SECONDS)) {
                process.destroyForcibly();
                throw new IllegalStateException("KataGo version check timed out");
            }
            if (process.exitValue() != 0) throw new IllegalStateException("KataGo version check failed");
            System.out.println("KataGo startup OK. Metal analysis still requires a real Mac test.");
            return;
        }
        GameController game = new GameController();
        game.newGoGame(args.length == 0 ? 19 : Integer.parseInt(args[0]));
        try (KataGoAdapter engine = KataGoInstallation.locate().start()) {
            KataGoAnalysis result = engine.analyze(game, 7.5, 10).get(180, TimeUnit.SECONDS);
            if (result.visits() <= 0 || result.moves().isEmpty() || !Double.isFinite(result.blackWinRate()))
                throw new IllegalStateException("KataGo returned no usable analysis");
            System.out.println("KataGo analysis OK: " + result.visits() + " visits on " + game.game().boardSize() + "x" + game.game().boardSize());
        }
    }

    private KataGoCheck() { }
}
