package com.tayek.mf;

import static org.junit.jupiter.api.Assertions.*;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.file.Files;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class GameControllerTest {
    @Test void newGoGameStartsEmptyAndCanBeSaved() throws Exception {
        for (int size = 2; size <= 25; size++) {
            GameController controller = new GameController();
            controller.newGoGame(size);
            assertEquals(GameType.GO, controller.game().type());
            assertEquals(size, controller.position().width());
            assertEquals(size, controller.position().height());
            assertEquals(0, controller.position().moveNumber());
            assertEquals(Stone.BLACK, controller.position().sideToMove());
            assertNull(controller.file());
            assertFalse(controller.modified());
            assertTrue(controller.move(size - 1, size - 1));
            assertEquals(Stone.BLACK, controller.position().stoneAt(size - 1, size - 1));
            var path = Files.createTempFile("mf-new-game-", ".sgf");
            try {
                controller.save(path);
                GameController loaded = new GameController();
                loaded.open(path);
                assertEquals(size, loaded.game().boardSize());
                assertTrue(loaded.right());
                assertEquals(Stone.BLACK, loaded.position().stoneAt(size - 1, size - 1));
            } finally {
                Files.deleteIfExists(path);
            }
        }
        for (int size : new int[] {-1, 0, 1, 26, 27}) {
            assertThrows(IllegalArgumentException.class, () -> new GameController().newGoGame(size));
        }
    }

    @Test void largeBoardEditsAndSnapshotsPreserveEdgeMoves() {
        GameController controller = new GameController();
        controller.newGoGame(25);
        assertTrue(controller.move(24, 0));
        assertTrue(controller.move(0, 24));
        assertTrue(controller.move(24, 24));
        assertTrue(controller.undo());
        assertEquals(Stone.EMPTY, controller.position().stoneAt(24, 24));
        assertTrue(controller.redo());
        GameController copy = new GameController();
        copy.openSnapshot(controller.snapshot());
        assertEquals(25, copy.position().width());
        assertEquals(Stone.BLACK, copy.position().stoneAt(24, 0));
        assertEquals(Stone.WHITE, copy.position().stoneAt(0, 24));
        assertEquals(Stone.BLACK, copy.position().stoneAt(24, 24));
        assertTrue(copy.pass());
        assertEquals(3, controller.position().moveNumber());
        assertTrue(controller.current().children().isEmpty());
    }

    @Test void analysisSnapshotIsIndependentAndPreservesSelection() {
        GameController original = new GameController();
        original.open(SgfReader.read("(;GM[1]SZ[9]C[root];B[aa];W[bb](;B[cc])(;B[dd]C[branch]))"));
        assertTrue(original.right());
        assertTrue(original.right());
        assertTrue(original.right());
        assertTrue(original.down());
        assertEquals(3, original.current().move().x());
        assertTrue(original.move(4, 4)); // unsaved edit included in the snapshot
        GameController.Snapshot snapshot = original.snapshot();
        GameController analysis = new GameController();
        analysis.openSnapshot(snapshot);
        assertEquals(original.path().size(), analysis.path().size());
        assertEquals(4, analysis.current().move().x());
        assertNotSame(original.game().tree().root(), analysis.game().tree().root());
        assertNull(analysis.file());
        assertFalse(analysis.modified());
        assertTrue(analysis.move(5, 5));
        assertEquals(4, original.current().move().x());
        assertEquals(0, original.current().children().size());
        assertEquals(5, analysis.current().move().x());
        assertEquals("branch",analysis.current().parent().parent().property("C").get(0));
        assertThrows(IllegalArgumentException.class,
                () -> analysis.openSnapshot(new GameController.Snapshot(snapshot.sgf(), java.util.List.of(99))));
    }

    @Test void variationsObserversAndRoundTrip() throws Exception {
        GameController controller = new GameController();
        var events = new ArrayList<GameController.Change>();
        controller.addObserver((c, change) -> events.add(change));
        ByteArrayOutputStream text = new ByteArrayOutputStream();
        MfCli cli = new MfCli(controller, new PrintStream(text));
        controller.open(SgfReader.read("(;GM[1]SZ[9];B[aa];W[bb];B[cc])"));
        assertTrue(controller.right());
        assertTrue(controller.right());
        assertTrue(controller.right());
        assertTrue(controller.left());
        assertTrue(controller.move(4, 4));
        assertEquals(2, controller.current().parent().children().size());
        assertTrue(controller.up()); // wraps to original variation
        assertEquals(2, controller.current().move().x());
        assertTrue(controller.down()); // wraps back to new variation
        assertEquals(4, controller.current().move().x());
        assertTrue(controller.undo());
        assertEquals(1, controller.current().children().size());
        assertTrue(controller.redo());
        assertEquals(4, controller.current().move().x());
        var path = Files.createTempFile("mf-controller-", ".sgf");
        try {
            controller.save(path);
            GameController reopened = new GameController();
            reopened.open(path);
            assertTrue(reopened.right());
            assertTrue(reopened.right());
            assertEquals(2, reopened.current().children().size());
        } finally {
            Files.deleteIfExists(path);
        }
        assertTrue(events.contains(GameController.Change.NAVIGATED));
        assertTrue(events.contains(GameController.Change.EDITED));
        assertTrue(text.toString().contains("Move "));
    }
}
