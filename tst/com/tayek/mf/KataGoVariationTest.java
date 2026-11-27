package com.tayek.mf;

import static org.junit.jupiter.api.Assertions.*;
import java.util.List;
import org.junit.jupiter.api.Test;

class KataGoVariationTest {
    @Test void convertsCoordinatesAndAlternatesPlayers() {
        List<Move> moves = KataGoVariation.moves(List.of("D16", "Q4", "pass", "T1"), 19, 19, Stone.BLACK);
        assertEquals(new Move(3, 3, Stone.BLACK), moves.get(0));
        assertEquals(new Move(15, 15, Stone.WHITE), moves.get(1));
        assertEquals(new Move(-1, -1, Stone.BLACK), moves.get(2));
        assertEquals(new Move(18, 18, Stone.WHITE), moves.get(3));
    }

    @Test void playsLargeBoardVariationWithoutChangingSource() {
        GameController source = new GameController();
        source.newGoGame(25);
        assertTrue(source.move(24, 0));
        GameController copy = new GameController();
        copy.openSnapshot(source.snapshot());
        BoardPosition position = copy.position();
        for (Move move : KataGoVariation.moves(List.of("Z1", "A25", "pass", "U20"),
                25, 25, position.sideToMove())) {
            assertEquals(move.stone(), position.sideToMove());
            assertTrue(move.x() < 0 ? position.pass() : position.play(move.x(), move.y()));
        }
        assertEquals(Stone.WHITE, position.stoneAt(24, 24));
        assertEquals(Stone.BLACK, position.stoneAt(0, 0));
        assertEquals(Stone.BLACK, position.stoneAt(19, 5));
        assertEquals(1, source.position().moveNumber());
        assertEquals(Stone.EMPTY, source.position().stoneAt(24, 24));
        assertTrue(source.current().children().isEmpty());
    }

    @Test void rejectsInvalidAndOutOfBoundsMoves() {
        assertThrows(IllegalArgumentException.class,
                () -> KataGoVariation.moves(List.of("I9"), 19, 19, Stone.BLACK));
        assertThrows(IllegalArgumentException.class,
                () -> KataGoVariation.moves(List.of("T19"), 9, 9, Stone.BLACK));
        assertThrows(IllegalArgumentException.class,
                () -> KataGoVariation.moves(List.of("D0"), 19, 19, Stone.BLACK));
    }
}
