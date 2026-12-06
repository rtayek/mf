package com.tayek.mf;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class HoshiTest {
    @Test void placesNinePointsOnNineteenByNineteenBoard() {
        assertEquals(List.of(
            new Hoshi.Point(3,3),new Hoshi.Point(3,9),new Hoshi.Point(3,15),
            new Hoshi.Point(9,3),new Hoshi.Point(9,9),new Hoshi.Point(9,15),
            new Hoshi.Point(15,3),new Hoshi.Point(15,9),new Hoshi.Point(15,15)),
            Hoshi.points(19,19));
    }

    @Test void placesNinePointsOnOddBoardsLargerThanNineteen() {
        assertEquals(List.of(
            new Hoshi.Point(3,3),new Hoshi.Point(3,10),new Hoshi.Point(3,17),
            new Hoshi.Point(10,3),new Hoshi.Point(10,10),new Hoshi.Point(10,17),
            new Hoshi.Point(17,3),new Hoshi.Point(17,10),new Hoshi.Point(17,17)),
            Hoshi.points(21,21));
        assertEquals(List.of(
            new Hoshi.Point(3,3),new Hoshi.Point(3,12),new Hoshi.Point(3,21),
            new Hoshi.Point(12,3),new Hoshi.Point(12,12),new Hoshi.Point(12,21),
            new Hoshi.Point(21,3),new Hoshi.Point(21,12),new Hoshi.Point(21,21)),
            Hoshi.points(25,25));
    }

    @Test void placesFivePointsOnThirteenByThirteenBoard() {
        assertEquals(List.of(
            new Hoshi.Point(3,3),new Hoshi.Point(3,9),new Hoshi.Point(6,6),
            new Hoshi.Point(9,3),new Hoshi.Point(9,9)),
            Hoshi.points(13,13));
    }

    @Test void placesFivePointsOnNineByNineBoard() {
        assertEquals(List.of(
            new Hoshi.Point(2,2),new Hoshi.Point(2,6),new Hoshi.Point(4,4),
            new Hoshi.Point(6,2),new Hoshi.Point(6,6)),
            Hoshi.points(9,9));
    }

    @Test void omitsPointsOnNonstandardBoards() {
        assertEquals(List.of(),Hoshi.points(7,7));
        assertEquals(List.of(),Hoshi.points(20,20));
        assertEquals(List.of(),Hoshi.points(19,13));
    }
}
