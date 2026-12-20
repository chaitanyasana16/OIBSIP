package com.guessinggame;

import com.guessinggame.console.ConsoleGame;
import com.guessinggame.engine.GameEngine;
import com.guessinggame.engine.ScoreBoard;
import com.guessinggame.gui.GameFrame;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import java.util.Random;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Entry point supporting both {@code console} and {@code gui} modes (defaults to {@code gui}).
 */
public final class Main {

    private static final Logger LOGGER = Logger.getLogger(Main.class.getName());

    private Main() {
        // Entry point
    }

    /**
     * Launches the application in GUI mode (default) or console mode based on {@code args[0]}.
     */
    public static void main(String[] args) {
        String mode = args.length == 0 ? "gui" : args[0].trim().toLowerCase();

        GameEngine engine = new GameEngine(new Random());
        ScoreBoard scoreBoard = new ScoreBoard();

        switch (mode) {
            case "console" -> new ConsoleGame(engine, scoreBoard).run();
            case "gui" -> SwingUtilities.invokeLater(() -> {
                try {
                    UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
                } catch (Exception ex) {
                    LOGGER.log(Level.WARNING, "Could not apply system look and feel; using default.", ex);
                }
                new GameFrame(engine, scoreBoard).setVisible(true);
            });
            default -> {
                System.out.println("Usage: java -jar target/guessing-game.jar [console|gui]");
                System.out.println("Unknown mode: " + args[0]);
            }
        }
    }
}
