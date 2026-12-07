package com.tayek.mf;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MfTitleTest {
    @Test
    void analysisBoardTitleStartsWithOriginalFileName() {
        assertEquals("game.sgf — Analysis Board", Mf.windowTitle("game.sgf", true, false));
    }
}
