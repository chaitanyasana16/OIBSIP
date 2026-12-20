package com.guessinggame.gui;

import com.guessinggame.engine.GameEngine;
import com.guessinggame.engine.ScoreBoard;
import com.guessinggame.model.Difficulty;
import com.guessinggame.model.GuessResult;
import com.guessinggame.model.RoundRecord;
import com.guessinggame.model.RoundState;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.KeyEvent;
import java.io.Serial;

/**
 * Swing GUI for the Number Guessing Game, powered by {@link GameEngine} and {@link ScoreBoard}.
 */
public class GameFrame extends JFrame {

    @Serial
    private static final long serialVersionUID = 1L;

    private static final Color COLOR_TOO_HIGH = new Color(185, 28, 28);
    private static final Color COLOR_TOO_LOW = new Color(29, 78, 216);
    private static final Color COLOR_CORRECT = new Color(22, 101, 52);
    private static final Color COLOR_MUTED = new Color(85, 95, 110);
    private static final String[] SCOREBOARD_COLUMNS = {"Round", "Difficulty", "Attempts", "Result"};

    private final transient GameEngine engine;
    private final transient ScoreBoard scoreBoard;

    private final JComboBox<Difficulty> difficultyCombo = new JComboBox<>(Difficulty.values());
    private final JButton newGameButton = new JButton("New Game");

    private final JLabel rangeLabel = new JLabel();
    private final JTextField guessField = new JTextField(12);
    private final JButton guessButton = new JButton("Guess");
    private final JLabel hintLabel = new JLabel("Enter a number and click Guess!");
    private final JLabel smartHintLabel = new JLabel(" ");
    private final JLabel attemptLabel = new JLabel();
    private final JProgressBar attemptsBar = new JProgressBar();

    private final DefaultListModel<String> historyModel = new DefaultListModel<>();
    private final JList<String> historyList = new JList<>(historyModel);

    private final DefaultTableModel scoreboardModel = new DefaultTableModel(SCOREBOARD_COLUMNS, 0) {
        @Serial
        private static final long serialVersionUID = 1L;

        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable scoreboardTable = new JTable(scoreboardModel);
    private final JLabel summaryLabel = new JLabel("No rounds played yet.");

    /**
     * Creates and initializes the main game window.
     */
    public GameFrame(GameEngine engine, ScoreBoard scoreBoard) {
        super("Number Guessing Game");
        this.engine = engine;
        this.scoreBoard = scoreBoard;
        initUi();
        difficultyCombo.setSelectedItem(Difficulty.MEDIUM);
        startNewRound();
    }

    private void initUi() {
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(680, 560));

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(new EmptyBorder(14, 18, 14, 18));

        // Top controls: difficulty selector + New Game button
        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        JLabel diffLabel = new JLabel("Difficulty:");
        diffLabel.setDisplayedMnemonic(KeyEvent.VK_D);
        diffLabel.setLabelFor(difficultyCombo);
        difficultyCombo.setToolTipText("Choose difficulty for the next round");

        newGameButton.setMnemonic(KeyEvent.VK_N);
        newGameButton.setToolTipText("Start a new round with the selected difficulty");
        newGameButton.addActionListener(e -> startNewRound());

        topPanel.add(diffLabel);
        topPanel.add(difficultyCombo);
        topPanel.add(newGameButton);
        root.add(topPanel, BorderLayout.NORTH);

        // Center area: input controls + history + scoreboard
        JPanel centerPanel = new JPanel(new BorderLayout(0, 12));

        // Game interaction card
        JPanel gamePanel = new JPanel(new GridBagLayout());
        gamePanel.setBorder(BorderFactory.createTitledBorder("Current Round"));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 8, 6, 8);
        gbc.anchor = GridBagConstraints.WEST;

        rangeLabel.setFont(rangeLabel.getFont().deriveFont(Font.BOLD, 14f));
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 3;
        gamePanel.add(rangeLabel, gbc);

        gbc.gridwidth = 1;
        gbc.gridy = 1;
        JLabel guessPrompt = new JLabel("Your Guess:");
        guessPrompt.setDisplayedMnemonic(KeyEvent.VK_G);
        guessPrompt.setLabelFor(guessField);
        gamePanel.add(guessPrompt, gbc);

        gbc.gridx = 1;
        guessField.setToolTipText("Enter a whole number within the current range");
        gamePanel.add(guessField, gbc);

        gbc.gridx = 2;
        guessButton.setMnemonic(KeyEvent.VK_S);
        guessButton.setToolTipText("Submit your guess (Enter)");
        guessButton.addActionListener(e -> handleGuess());
        gamePanel.add(guessButton, gbc);

        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 3;
        hintLabel.setFont(hintLabel.getFont().deriveFont(Font.BOLD, 14f));
        hintLabel.setForeground(COLOR_MUTED);
        gamePanel.add(hintLabel, gbc);

        gbc.gridy = 3;
        smartHintLabel.setForeground(COLOR_MUTED);
        gamePanel.add(smartHintLabel, gbc);

        gbc.gridy = 4;
        gbc.gridwidth = 1;
        gamePanel.add(attemptLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1.0;
        attemptsBar.setStringPainted(true);
        gamePanel.add(attemptsBar, gbc);

        centerPanel.add(gamePanel, BorderLayout.NORTH);

        // History & Scoreboard side by side
        JPanel listsPanel = new JPanel(new GridBagLayout());
        GridBagConstraints listGbc = new GridBagConstraints();
        listGbc.insets = new Insets(0, 0, 0, 10);
        listGbc.fill = GridBagConstraints.BOTH;
        listGbc.weighty = 1.0;

        JPanel historyPanel = new JPanel(new BorderLayout());
        historyPanel.setBorder(BorderFactory.createTitledBorder("Guesses So Far"));
        JScrollPane historyScroll = new JScrollPane(historyList);
        historyScroll.setPreferredSize(new Dimension(210, 190));
        historyPanel.add(historyScroll, BorderLayout.CENTER);

        listGbc.gridx = 0;
        listGbc.weightx = 0.35;
        listsPanel.add(historyPanel, listGbc);

        JPanel scoreboardPanel = new JPanel(new BorderLayout());
        scoreboardPanel.setBorder(BorderFactory.createTitledBorder("Session Scoreboard"));
        scoreboardTable.getTableHeader().setReorderingAllowed(false);
        JScrollPane tableScroll = new JScrollPane(scoreboardTable);
        tableScroll.setPreferredSize(new Dimension(380, 190));
        scoreboardPanel.add(tableScroll, BorderLayout.CENTER);

        listGbc.gridx = 1;
        listGbc.weightx = 0.65;
        listGbc.insets = new Insets(0, 0, 0, 0);
        listsPanel.add(scoreboardPanel, listGbc);

        centerPanel.add(listsPanel, BorderLayout.CENTER);
        root.add(centerPanel, BorderLayout.CENTER);

        // Bottom summary bar
        JPanel bottomPanel = new JPanel(new BorderLayout());
        bottomPanel.setBorder(new EmptyBorder(4, 2, 0, 2));
        summaryLabel.setForeground(COLOR_MUTED);
        bottomPanel.add(summaryLabel, BorderLayout.WEST);

        JButton quitButton = new JButton("Quit");
        quitButton.setMnemonic(KeyEvent.VK_Q);
        quitButton.setToolTipText("View session summary and exit");
        quitButton.addActionListener(e -> handleQuit());
        bottomPanel.add(quitButton, BorderLayout.EAST);

        root.add(bottomPanel, BorderLayout.SOUTH);

        setContentPane(root);
        getRootPane().setDefaultButton(guessButton);
        pack();
        setLocationRelativeTo(null);
    }

    private void startNewRound() {
        Difficulty selected = (Difficulty) difficultyCombo.getSelectedItem();
        if (selected == null) {
            selected = Difficulty.MEDIUM;
        }
        engine.startRound(selected);

        rangeLabel.setText("Guess a number between " + selected.getMin() + " and " + selected.getMax()
                + " (" + selected.getLabel() + ")");
        hintLabel.setText("Enter a number and click Guess!");
        hintLabel.setForeground(COLOR_MUTED);
        smartHintLabel.setText("Valid range: " + engine.getLow() + " to " + engine.getHigh()
                + " (" + engine.getRemainingNumbersCount() + " valid numbers remain).");
        historyModel.clear();

        guessField.setText("");
        guessField.setEnabled(true);
        guessButton.setEnabled(true);
        updateAttemptIndicators();
        guessField.requestFocusInWindow();
    }

    private void handleGuess() {
        if (engine.getState() != RoundState.IN_PROGRESS) {
            return;
        }

        String raw = guessField.getText().trim();
        guessField.setText("");
        guessField.requestFocusInWindow();

        if (raw.isEmpty()) {
            hintLabel.setText("Please enter a number. (Attempt not used)");
            hintLabel.setForeground(COLOR_TOO_HIGH);
            return;
        }

        final int guessValue;
        try {
            guessValue = Integer.parseInt(raw);
        } catch (NumberFormatException ex) {
            hintLabel.setText("Invalid number '" + raw + "'. (Attempt not used)");
            hintLabel.setForeground(COLOR_TOO_HIGH);
            return;
        }

        final GuessResult result;
        try {
            result = engine.guess(guessValue);
        } catch (IllegalArgumentException ex) {
            hintLabel.setText(ex.getMessage() + " (Attempt not used)");
            hintLabel.setForeground(COLOR_TOO_HIGH);
            return;
        }

        historyModel.addElement(guessValue + " -> " + result.getMessage());
        historyList.ensureIndexIsVisible(historyModel.getSize() - 1);

        switch (result) {
            case TOO_HIGH -> {
                hintLabel.setText(result.getMessage());
                hintLabel.setForeground(COLOR_TOO_HIGH);
            }
            case TOO_LOW -> {
                hintLabel.setText(result.getMessage());
                hintLabel.setForeground(COLOR_TOO_LOW);
            }
            case CORRECT -> {
                hintLabel.setText(result.getMessage());
                hintLabel.setForeground(COLOR_CORRECT);
            }
        }

        updateAttemptIndicators();

        if (engine.getState() == RoundState.IN_PROGRESS) {
            smartHintLabel.setText("The number is between " + engine.getLow() + " and " + engine.getHigh()
                    + " (" + engine.getRemainingNumbersCount() + " valid numbers remain).");
        } else {
            finishRound();
        }
    }

    private void updateAttemptIndicators() {
        int used = engine.getAttemptsUsed();
        int max = engine.getMaxAttempts();
        int remaining = engine.getAttemptsRemaining();

        int displayAttempt = (engine.getState() == RoundState.IN_PROGRESS)
                ? Math.min(used + 1, max)
                : used;
        attemptLabel.setText("Attempt " + displayAttempt + " of " + max);

        attemptsBar.setMaximum(max);
        attemptsBar.setValue(remaining);
        attemptsBar.setString(remaining + " attempt(s) remaining");
    }

    private void finishRound() {
        guessField.setEnabled(false);
        guessButton.setEnabled(false);

        boolean won = engine.getState() == RoundState.WON;
        int secret = engine.getSecret();
        RoundRecord record = scoreBoard.recordRound(
                engine.getDifficulty(),
                secret,
                engine.getAttemptsUsed(),
                won
        );

        scoreboardModel.addRow(new Object[]{
                record.roundNumber(),
                record.difficulty().getLabel(),
                record.attemptsUsed() + " / " + record.difficulty().getMaxAttempts(),
                won ? "WON" : "LOST (" + secret + ")"
        });
        String bestText = scoreBoard.getBestAttempts().isPresent()
                ? String.valueOf(scoreBoard.getBestAttempts().getAsInt())
                : "-";
        summaryLabel.setText(String.format(
                "%s   |   Wins: %d/%d (%.1f%%)   |   Best: %s",
                record.summaryLine(),
                scoreBoard.getWins(),
                scoreBoard.getRoundsPlayed(),
                scoreBoard.getWinRatePercent(),
                bestText
        ));

        String dialogMessage = won
                ? "Correct! You guessed " + secret + " in " + record.attemptsUsed() + " attempt(s).\n\nPlay again?"
                : "You Lost! The number was " + secret + ".\n\nPlay again?";

        Object[] options = {"Play Again", "Quit"};
        int choice = JOptionPane.showOptionDialog(
                this,
                dialogMessage,
                won ? "Round Won!" : "Round Lost",
                JOptionPane.YES_NO_OPTION,
                won ? JOptionPane.INFORMATION_MESSAGE : JOptionPane.WARNING_MESSAGE,
                null,
                options,
                options[0]
        );

        if (choice == JOptionPane.YES_OPTION) {
            startNewRound();
        } else if (choice == JOptionPane.NO_OPTION) {
            handleQuit();
        }
    }

    private void handleQuit() {
        JOptionPane.showMessageDialog(
                this,
                scoreBoard.formatSessionSummary(),
                "Session Summary",
                JOptionPane.INFORMATION_MESSAGE
        );
        dispose();
    }
}
