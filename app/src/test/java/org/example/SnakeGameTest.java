package org.example;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.KeyEvent;
import org.junit.jupiter.api.Test;

class SnakeGameTest {

    /** Creates a game with its Swing timer stopped so tests control every tick. */
    private SnakeGame newGame() {
        SnakeGame game = new SnakeGame(600, 600);
        game.gameLoop.stop();
        return game;
    }

    private void press(SnakeGame game, int keyCode) {
        game.keyPressed(new KeyEvent(game, KeyEvent.KEY_PRESSED,
                System.currentTimeMillis(), 0, keyCode, KeyEvent.CHAR_UNDEFINED));
    }

    @Test
    void startsStationaryAndNotGameOver() {
        SnakeGame game = newGame();
        assertEquals(0, game.velocityX);
        assertEquals(0, game.velocityY);
        assertFalse(game.gameOver);
    }

    @Test
    void arrowKeyChangesDirection() {
        SnakeGame game = newGame();
        press(game, KeyEvent.VK_RIGHT);
        assertEquals(1, game.velocityX);
        assertEquals(0, game.velocityY);
    }

    @Test
    void snakeCannotReverseOntoItself() {
        SnakeGame game = newGame();
        press(game, KeyEvent.VK_RIGHT);
        press(game, KeyEvent.VK_LEFT); // opposite direction must be ignored
        assertEquals(1, game.velocityX);
    }

    @Test
    void hittingTheWallEndsTheGame() {
        SnakeGame game = newGame();
        press(game, KeyEvent.VK_UP);
        for (int i = 0; i < 50 && !game.gameOver; i++) {
            game.move();
        }
        assertTrue(game.gameOver);
    }
}
