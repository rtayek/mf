package com.tayek.mf;

import static org.junit.jupiter.api.Assertions.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class KataGoSgfTest {
    @TempDir Path directory;

    private KataGoAnalysis analysis(int visits, String move) {
        return new KataGoAnalysis("query]\\\"", 1, "W", visits, .625, 2.75,
                List.of(new KataGoAnalysis.Candidate(move, visits, .63, 3.0, List.of(move, "pass"))));
    }

    @Test void analysisRoundTripsWithCommentsMarksAndVariations() throws Exception {
        GameController source = new GameController();
        source.open(SgfReader.read("(;GM[1]SZ[25]C[Original]CR[aa]LB[bb:B]XX[keep];B[cc](;W[dd])(;W[ee]))"));
        GameController copy = new GameController();
        copy.openAnalysisCopy(source);
        var result = analysis(500, "Z25");
        copy.recordAnalysis(result);
        assertTrue(copy.modified());
        assertFalse(source.modified());
        assertTrue(source.current().property("MFKA").isEmpty());
        Path saved = directory.resolve("game-analysis.sgf");
        copy.save(saved);
        copy.open(saved);
        assertEquals(result, KataGoSgf.read(copy.current()).orElseThrow());
        assertEquals(List.of("aa", "ya"), copy.current().property("CR"));
        assertTrue(copy.current().property("C").getFirst().startsWith("Original\n\nKataGo"));
        assertEquals(List.of("bb:B"), copy.current().property("LB"));
        assertEquals(List.of("keep"), copy.current().property("XX"));
        assertEquals(2, copy.current().children().getFirst().children().size());
        copy.recordAnalysis(analysis(700, "D4"));
        assertEquals(List.of("aa", "dv"), copy.current().property("CR"));
        assertEquals(1, copy.current().property("C").getFirst().split("KataGo analysis", -1).length - 1);
        assertTrue(copy.undo());
        assertEquals(result, KataGoSgf.read(copy.current()).orElseThrow());
        assertFalse(copy.modified());
        assertTrue(copy.redo());
        copy.save();
        assertFalse(copy.modified());
    }

    @Test void firstSaveProtectsOriginalAndLaterSavesUseAnalysisFile() throws Exception {
        Path original = directory.resolve("game.sgf");
        Files.writeString(original, "(;GM[1]SZ[19])");
        GameController source = new GameController();
        source.open(original);
        GameController copy = new GameController();
        copy.openAnalysisCopy(source);
        assertNull(copy.file());
        assertEquals(directory.resolve("game-analysis.sgf"), copy.suggestedFile());
        assertThrows(IllegalArgumentException.class, () -> copy.save(original));
        GameController nested = new GameController();
        nested.openAnalysisCopy(copy);
        assertThrows(IllegalArgumentException.class, () -> nested.save(original));
        Path alias = directory.resolve("original-alias.sgf");
        Files.createLink(alias, original);
        assertThrows(IllegalArgumentException.class, () -> copy.save(alias));
        copy.recordAnalysis(analysis(500, "D4"));
        copy.save(copy.suggestedFile());
        copy.right();
        copy.save();
        assertEquals("(;GM[1]SZ[19])", Files.readString(original));
        GameController next = new GameController();
        next.openAnalysisCopy(copy);
        assertEquals(copy.file(), next.suggestedFile());
        next.save(next.suggestedFile());
    }

    @Test void reopenedAnalysisWithCustomNameSavesBackToThatFile() throws Exception {
        GameController source = new GameController();
        source.newGoGame(19);
        source.move(3, 3);
        source.recordAnalysis(analysis(500, "Q4"));
        Path file = directory.resolve("review.sgf");
        source.save(file);
        source.open(file);
        GameController copy = new GameController();
        copy.openAnalysisCopy(source);
        assertEquals(file, copy.suggestedFile());
        copy.save(file);
        assertFalse(copy.modified());
    }

    @Test void storedResultsStayAtTheirOwnPositionsAndDoNotAccumulate() {
        GameController c = new GameController();
        c.open(SgfReader.read("(;GM[1]SZ[19]CR[dd]C[Keep];B[aa])"));
        c.recordAnalysis(analysis(500, "D16"));
        var before = c.current().properties();
        c.recordAnalysis(analysis(500, "D16"));
        assertEquals(before, c.current().properties());
        c.recordAnalysis(analysis(600, "Q4"));
        assertEquals(List.of("dd", "pp"), c.current().property("CR"));
        c.right();
        assertTrue(KataGoSgf.read(c.current()).isEmpty());
        assertTrue(c.current().property("CR").isEmpty());
        c.recordAnalysis(analysis(100, "pass"));
        assertTrue(c.current().property("CR").isEmpty());
        c.left();
        assertEquals(600, KataGoSgf.read(c.current()).orElseThrow().visits());
    }

    @Test void malformedOrFutureMetadataDoesNotPreventViewingGame() {
        var root = SgfReader.read("(;GM[1]MFKA[future][broken]C[Keep])").games().getFirst().tree().root();
        assertTrue(KataGoSgf.read(root).isEmpty());
    }
}
