package org.example;

import java.awt.GraphicsEnvironment;
import javax.swing.*;

public class App {
    public static void main(String[] args) throws Exception {
        // Swing needs a display. In CI or a container there is none, so exit
        // cleanly with a clear message instead of a HeadlessException stack trace.
        // This also lets the pipeline smoke-test the packaged image.
        if (GraphicsEnvironment.isHeadless()) {
            System.out.println("Snake needs a display to run. Headless environment detected, exiting.");
            return;
        }

        int boardWidth = 600;
        int boardHeight = boardWidth;

        JFrame frame = new JFrame("Snake");
        frame.setVisible(true);
        frame.setSize(boardWidth,boardHeight);
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        
        SnakeGame snakeGame = new SnakeGame(boardWidth,boardHeight);
        frame.add(snakeGame);
        frame.pack();
        snakeGame.requestFocus();
        

    }
}
