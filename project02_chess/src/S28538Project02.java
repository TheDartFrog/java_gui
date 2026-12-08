import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.URISyntaxException;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import javax.imageio.ImageIO;

////////////////////////////////////////////////////
public class S28538Project02 extends Frame {
    private static final long serialVersionUID = 1L;

    private final ChessGame game;
    private final ChessboardIO chessInputOutput;
    private final ChessboardCanvas boardCanvas;

    private final Label statusLabel;
    private final Label infoLabel;
    private final Button saveButton;
    private final Button loadButton;
    private final Button newGameButton;
    private final Button switchTurnButton;

    private final String chessGameID;
    private String lastDirectory;

    public S28538Project02() {
        this(null);
    }

    public S28538Project02(String initialFileToLoad) {
        this.game = new ChessGame();
        this.chessInputOutput = new ChessboardIO();
        this.chessGameID = UUID.randomUUID().toString().substring(0, 8);
        this.lastDirectory = resolveDefaultSaveDirectory();

        setTitle("Chess! White's turn");
        setLayout(new BorderLayout());
        setBackground(new Color(38, 40, 44));

        // Top status bar
        Panel topPanel = new Panel(new BorderLayout(12, 0));
        topPanel.setBackground(new Color(32, 34, 38));

        statusLabel = new Label("  White's turn", Label.LEFT);
        statusLabel.setForeground(Color.WHITE);
        statusLabel.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 16));

        infoLabel = new Label("Click or drag a piece to move  ", Label.RIGHT);
        infoLabel.setForeground(new Color(195, 200, 210));
        infoLabel.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));

        topPanel.add(statusLabel, BorderLayout.WEST);
        topPanel.add(infoLabel, BorderLayout.EAST);
        add(topPanel, BorderLayout.NORTH);

        // Center double-buffered pure-AWT Canvas chessboard
        boardCanvas = new ChessboardCanvas(game, this);
        add(boardCanvas, BorderLayout.CENTER);

        // Bottom toolbar
        Panel controlPanel = new Panel(new GridLayout(1, 4, 8, 0));
        controlPanel.setBackground(new Color(32, 34, 38));

        Font buttonFont = new Font(Font.SANS_SERIF, Font.BOLD, 14);

        saveButton = createStyledButton("Save (.bin)", new Color(46, 148, 72), Color.WHITE, buttonFont);
        loadButton = createStyledButton("Load (.bin)", new Color(48, 96, 200), Color.WHITE, buttonFont);
        newGameButton = createStyledButton("New Game", new Color(82, 86, 96), Color.WHITE, buttonFont);
        switchTurnButton = createStyledButton("Switch Turn", new Color(115, 88, 56), Color.WHITE, buttonFont);

        controlPanel.add(saveButton);
        controlPanel.add(loadButton);
        controlPanel.add(newGameButton);
        controlPanel.add(switchTurnButton);

        Panel southWrapper = new Panel(new BorderLayout());
        southWrapper.setBackground(new Color(32, 34, 38));
        southWrapper.add(controlPanel, BorderLayout.CENTER);
        add(southWrapper, BorderLayout.SOUTH);

        // Wire actions
        saveButton.addActionListener(e -> handleSave());
        loadButton.addActionListener(e -> handleLoad());
        newGameButton.addActionListener(e -> handleNewGame());
        switchTurnButton.addActionListener(e -> handleSwitchTurn());

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evt) {
                dispose();
                System.exit(0);
            }
        });

        game.initializeBoard();
        if (initialFileToLoad != null) {
            loadFromFilePath(initialFileToLoad);
        } else {
            refreshUI("Ready - White to move");
        }

        pack();
        setMinimumSize(getSize());
        setLocationRelativeTo(null);
    }

    private Button createStyledButton(String text, Color bg, Color fg, Font font) {
        Button b = new Button(text);
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFont(font);
        b.setPreferredSize(new Dimension(150, 44));
        return b;
    }

    private String resolveDefaultSaveDirectory() {
        File cwd = new File(System.getProperty("user.dir", "."));
        if (new File(cwd, "project02_chess").isDirectory()) {
            return new File(cwd, "project02_chess").getAbsolutePath();
        }
        return cwd.getAbsolutePath();
    }

    private void handleSave() {
        String defaultName = "Chessgame_" + chessGameID + "_" + System.currentTimeMillis() + ".bin";
        FileDialog dialog = new FileDialog(this, "Save Chess Position (.bin)", FileDialog.SAVE);
        dialog.setDirectory(lastDirectory);
        dialog.setFile(defaultName);
        dialog.setVisible(true);

        String dir = dialog.getDirectory();
        String file = dialog.getFile();
        if (dir == null || file == null) {
            return;
        }
        if (!file.toLowerCase(Locale.ROOT).endsWith(".bin")) {
            file = file + ".bin";
        }
        lastDirectory = dir;
        File target = new File(dir, file);

        try {
            int piecesSaved = chessInputOutput.savePositionToFile(game.getBoard(), target.getAbsolutePath());
            SimpleDateFormat formatter = new SimpleDateFormat("HH:mm:ss");
            refreshUI("Saved " + target.getName() + " (" + piecesSaved + " pieces, " + (piecesSaved * 2) + " bytes) at " + formatter.format(new Date()));
        } catch (IOException ex) {
            showMessageDialog("Save Error", "Failed to save file:\n" + ex.getMessage());
        }
    }

    private void handleLoad() {
        FileDialog dialog = new FileDialog(this, "Load Chess Position (.bin)", FileDialog.LOAD);
        dialog.setDirectory(lastDirectory);
        dialog.setFilenameFilter((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".bin"));
        dialog.setVisible(true);

        String dir = dialog.getDirectory();
        String file = dialog.getFile();
        if (dir == null || file == null) {
            return;
        }
        lastDirectory = dir;
        File target = new File(dir, file);
        loadFromFilePath(target.getAbsolutePath());
    }

    private void loadFromFilePath(String path) {
        try {
            Piece[][] loadedBoard = chessInputOutput.loadPositionFromFile(path);
            game.loadBoard(loadedBoard);
            boardCanvas.clearSelection();
            int pieceCount = countPieces(loadedBoard);
            refreshUI("Loaded " + new File(path).getName() + " (" + pieceCount + " pieces)");
            checkAndAnnounceGameOver();
        } catch (IOException ex) {
            showMessageDialog("Load Error", "Error loading savefile:\n" + ex.getMessage());
        }
    }

    private int countPieces(Piece[][] board) {
        int count = 0;
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (board[r][c] != null) {
                    count++;
                }
            }
        }
        return count;
    }

    private void handleNewGame() {
        game.initializeBoard();
        boardCanvas.clearSelection();
        refreshUI("New game started");
    }

    private void handleSwitchTurn() {
        game.switchTurn();
        boardCanvas.clearSelection();
        refreshUI("Turn switched to " + game.getCurrentTurn());
        checkAndAnnounceGameOver();
    }

    void onMoveCompleted(Move move, Piece movedPiece) {
        String note = movedPiece.PieceLabel() + ": " + toSquareName(move.fromRow, move.fromCol) + " -> " + toSquareName(move.toRow, move.toCol);
        if (move.isCastleKingside) {
            note = movedPiece.GetPieceColor() + " castled kingside (O-O)";
        } else if (move.isCastleQueenside) {
            note = movedPiece.GetPieceColor() + " castled queenside (O-O-O)";
        } else if (move.isEnPassant) {
            note += " (en passant)";
        }
        refreshUI(note);
        checkAndAnnounceGameOver();
    }

    private String toSquareName(int row, int col) {
        return "" + (char) ('a' + col) + (8 - row);
    }

    void refreshUI(String infoMessage) {
        String turnText;
        Color statusColor;
        switch (game.getGameState()) {
            case CHECK:
                turnText = "  " + game.getCurrentTurn() + "'s turn — CHECK!";
                statusColor = new Color(255, 110, 100);
                setTitle("Chess! " + game.getCurrentTurn() + " is in CHECK!");
                break;
            case CHECKMATE:
                turnText = "  CHECKMATE! " + game.getWinner() + " wins!";
                statusColor = new Color(255, 215, 80);
                setTitle("Chess! CHECKMATE — " + game.getWinner() + " wins!");
                break;
            case STALEMATE:
                turnText = "  STALEMATE — Draw!";
                statusColor = new Color(180, 210, 255);
                setTitle("Chess! STALEMATE (Draw)");
                break;
            default:
                turnText = "  " + game.getCurrentTurn() + "'s turn";
                statusColor = Color.WHITE;
                setTitle("Chess! Current turn: " + game.getCurrentTurn());
                break;
        }
        statusLabel.setText(turnText);
        statusLabel.setForeground(statusColor);
        if (infoMessage != null) {
            infoLabel.setText(infoMessage + "  ");
        }
        boardCanvas.repaint();
    }

    private void checkAndAnnounceGameOver() {
        if (game.getGameState() == ChessGame.GameState.CHECKMATE) {
            showGameOverDialog("Checkmate!", game.getWinner() + " wins by checkmate!");
        } else if (game.getGameState() == ChessGame.GameState.STALEMATE) {
            showGameOverDialog("Stalemate", "The game is a draw by stalemate.");
        }
    }

    Piece promptPromotionChoice(Piece.PieceColor color) {
        final Piece[] chosen = new Piece[]{new Queen(color)};
        Dialog dialog = new Dialog(this, "Pawn Promotion (" + color + ")", true);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.setBackground(new Color(40, 42, 48));

        Label prompt = new Label("Choose a piece to promote your pawn to:", Label.CENTER);
        prompt.setForeground(Color.WHITE);
        prompt.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 14));
        dialog.add(prompt, BorderLayout.NORTH);

        Panel choices = new Panel(new GridLayout(1, 4, 8, 8));
        choices.setBackground(new Color(40, 42, 48));
        Font f = new Font(Font.SANS_SERIF, Font.BOLD, 14);

        Button qBtn = createStyledButton("Queen", new Color(65, 115, 195), Color.WHITE, f);
        Button rBtn = createStyledButton("Rook", new Color(75, 82, 95), Color.WHITE, f);
        Button bBtn = createStyledButton("Bishop", new Color(75, 82, 95), Color.WHITE, f);
        Button nBtn = createStyledButton("Knight", new Color(75, 82, 95), Color.WHITE, f);

        qBtn.addActionListener(e -> { chosen[0] = new Queen(color); dialog.dispose(); });
        rBtn.addActionListener(e -> { chosen[0] = new Rook(color); dialog.dispose(); });
        bBtn.addActionListener(e -> { chosen[0] = new Bishop(color); dialog.dispose(); });
        nBtn.addActionListener(e -> { chosen[0] = new Horsey(color); dialog.dispose(); });

        choices.add(qBtn);
        choices.add(rBtn);
        choices.add(bBtn);
        choices.add(nBtn);
        dialog.add(choices, BorderLayout.CENTER);

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dialog.dispose();
            }
        });

        dialog.pack();
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
        return chosen[0];
    }

    private void showGameOverDialog(String title, String message) {
        Dialog dialog = new Dialog(this, title, true);
        dialog.setLayout(new BorderLayout(12, 12));
        dialog.setBackground(new Color(40, 42, 48));

        Label lbl = new Label("  " + message + "  ", Label.CENTER);
        lbl.setForeground(Color.WHITE);
        lbl.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 15));
        dialog.add(lbl, BorderLayout.CENTER);

        Panel buttons = new Panel(new FlowLayout(FlowLayout.CENTER, 10, 8));
        buttons.setBackground(new Color(40, 42, 48));
        Font f = new Font(Font.SANS_SERIF, Font.BOLD, 13);

        Button newBtn = createStyledButton("New Game", new Color(46, 148, 72), Color.WHITE, f);
        Button okBtn = createStyledButton("Keep Viewing", new Color(82, 86, 96), Color.WHITE, f);

        newBtn.addActionListener(e -> {
            dialog.dispose();
            handleNewGame();
        });
        okBtn.addActionListener(e -> dialog.dispose());

        buttons.add(newBtn);
        buttons.add(okBtn);
        dialog.add(buttons, BorderLayout.SOUTH);

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dialog.dispose();
            }
        });

        dialog.setSize(380, 140);
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    private void showMessageDialog(String title, String message) {
        Dialog dialog = new Dialog(this, title, true);
        dialog.setLayout(new BorderLayout(10, 10));
        dialog.setBackground(new Color(40, 42, 48));

        Panel msgPanel = new Panel(new GridLayout(0, 1, 0, 4));
        msgPanel.setBackground(new Color(40, 42, 48));
        for (String line : message.split("\n")) {
            Label l = new Label("  " + line + "  ", Label.CENTER);
            l.setForeground(Color.WHITE);
            l.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 14));
            msgPanel.add(l);
        }
        dialog.add(msgPanel, BorderLayout.CENTER);

        Panel btnPanel = new Panel(new FlowLayout(FlowLayout.CENTER, 8, 8));
        btnPanel.setBackground(new Color(40, 42, 48));
        Button okBtn = createStyledButton("OK", new Color(48, 96, 200), Color.WHITE, new Font(Font.SANS_SERIF, Font.BOLD, 13));
        okBtn.addActionListener(e -> dialog.dispose());
        btnPanel.add(okBtn);
        dialog.add(btnPanel, BorderLayout.SOUTH);

        dialog.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                dialog.dispose();
            }
        });

        dialog.pack();
        dialog.setSize(Math.max(380, dialog.getWidth() + 24), Math.max(135, dialog.getHeight() + 24));
        dialog.setResizable(false);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    public static void main(String[] args) {
        String initialFile = (args.length > 0) ? args[0] : null;
        EventQueue.invokeLater(() -> {
            S28538Project02 frame = new S28538Project02(initialFile);
            frame.setVisible(true);
        });
    }
}

//////////////////////////////////////////////////// Pure AWT Double-Buffered Board Canvas

class ChessboardCanvas extends Canvas {
    private static final long serialVersionUID = 1L;
    private static final int DEFAULT_SQUARE_SIZE = 80;
    private static final int BOARD_PIXELS = DEFAULT_SQUARE_SIZE * 8;

    private final ChessGame game;
    private final S28538Project02 parentFrame;
    private final SpriteStore sprites;

    private BufferedImage backBuffer;

    private int selectedRow = -1;
    private int selectedCol = -1;
    private List<Move> legalMoves = Collections.emptyList();

    private boolean dragging = false;
    private boolean didDrag = false;
    private boolean deselectOnRelease = false;
    private int dragStartRow = -1;
    private int dragStartCol = -1;
    private int dragPixelX = 0;
    private int dragPixelY = 0;

    public ChessboardCanvas(ChessGame game, S28538Project02 parentFrame) {
        this.game = game;
        this.parentFrame = parentFrame;
        this.sprites = new SpriteStore();

        setPreferredSize(new Dimension(BOARD_PIXELS, BOARD_PIXELS));
        setBackground(new Color(38, 40, 44));

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (e.getButton() != MouseEvent.BUTTON1) {
                    clearSelection();
                    return;
                }
                handleMousePressed(e.getX(), e.getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                handleMouseDragged(e.getX(), e.getY());
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                handleMouseReleased(e.getX(), e.getY());
            }
        };
        addMouseListener(mouseHandler);
        addMouseMotionListener(mouseHandler);
    }

    public void clearSelection() {
        selectedRow = -1;
        selectedCol = -1;
        legalMoves = Collections.emptyList();
        dragging = false;
        didDrag = false;
        deselectOnRelease = false;
        repaint();
    }

    private int getBoardPixelSize() {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return BOARD_PIXELS;
        }
        return Math.min(w, h);
    }

    private int getBoardOffsetX() {
        int w = getWidth();
        return (w <= 0) ? 0 : (w - getBoardPixelSize()) / 2;
    }

    private int getBoardOffsetY() {
        int h = getHeight();
        return (h <= 0) ? 0 : (h - getBoardPixelSize()) / 2;
    }

    private int[] pixelToSquare(int px, int py) {
        int size = getBoardPixelSize();
        int ox = getBoardOffsetX();
        int oy = getBoardOffsetY();
        int relX = px - ox;
        int relY = py - oy;
        if (relX < 0 || relY < 0 || relX >= size || relY >= size) {
            return null;
        }
        int col = (relX * 8) / size;
        int row = (relY * 8) / size;
        if (row < 0 || row > 7 || col < 0 || col > 7) {
            return null;
        }
        return new int[]{row, col};
    }

    private void handleMousePressed(int px, int py) {
        if (game.isGameOver()) {
            return;
        }
        int[] sq = pixelToSquare(px, py);
        if (sq == null) {
            clearSelection();
            return;
        }
        int row = sq[0];
        int col = sq[1];

        // If a piece is selected and the clicked square is a legal destination, perform the move immediately
        if (selectedRow != -1) {
            Move matchingMove = findLegalMove(row, col);
            if (matchingMove != null) {
                executeMove(matchingMove);
                return;
            }
        }

        Piece clicked = game.getPiece(row, col);
        if (clicked != null && clicked.GetPieceColor() == game.getCurrentTurn()) {
            deselectOnRelease = (row == selectedRow && col == selectedCol);
            selectedRow = row;
            selectedCol = col;
            legalMoves = game.getLegalMoves(row, col);
            dragging = true;
            didDrag = false;
            dragStartRow = row;
            dragStartCol = col;
            dragPixelX = px;
            dragPixelY = py;
            repaint();
        } else {
            if (clicked != null && parentFrame != null) {
                parentFrame.refreshUI("It is " + game.getCurrentTurn() + "'s turn!");
            }
            clearSelection();
        }
    }

    private void handleMouseDragged(int px, int py) {
        if (!dragging) {
            return;
        }
        didDrag = true;
        deselectOnRelease = false;
        dragPixelX = px;
        dragPixelY = py;
        repaint();
    }

    private void handleMouseReleased(int px, int py) {
        if (!dragging) {
            return;
        }
        boolean wasDragged = didDrag;
        boolean shouldDeselect = deselectOnRelease;
        dragging = false;
        didDrag = false;
        deselectOnRelease = false;

        if (wasDragged) {
            int[] sq = pixelToSquare(px, py);
            if (sq != null && (sq[0] != dragStartRow || sq[1] != dragStartCol)) {
                Move matchingMove = findLegalMove(sq[0], sq[1]);
                if (matchingMove != null) {
                    executeMove(matchingMove);
                    return;
                }
            }
        } else if (shouldDeselect) {
            clearSelection();
            return;
        }
        repaint();
    }

    private Move findLegalMove(int toRow, int toCol) {
        for (Move m : legalMoves) {
            if (m.toRow == toRow && m.toCol == toCol) {
                return m;
            }
        }
        return null;
    }

    private void executeMove(Move move) {
        Piece movingPiece = game.getPiece(move.fromRow, move.fromCol);
        Piece promoted = null;
        if (move.isPromotion) {
            promoted = (parentFrame != null)
                    ? parentFrame.promptPromotionChoice(movingPiece.GetPieceColor())
                    : new Queen(movingPiece.GetPieceColor());
        }
        game.applyMove(move, promoted);
        clearSelection();
        if (parentFrame != null) {
            parentFrame.onMoveCompleted(move, movingPiece);
        }
    }

    @Override
    public void update(Graphics g) {
        // Override update to prevent AWT background-erase flicker
        paint(g);
    }

    @Override
    public void paint(Graphics g) {
        int w = Math.max(getWidth(), 1);
        int h = Math.max(getHeight(), 1);
        if (backBuffer == null || backBuffer.getWidth() != w || backBuffer.getHeight() != h) {
            backBuffer = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        }
        Graphics2D g2 = backBuffer.createGraphics();
        try {
            renderScene(g2, w, h);
        } finally {
            g2.dispose();
        }
        g.drawImage(backBuffer, 0, 0, null);
    }

    public BufferedImage renderBoardToImage(int pixelSize) {
        BufferedImage img = new BufferedImage(pixelSize, pixelSize, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        try {
            renderBoardAt(g2, 0, 0, pixelSize);
        } finally {
            g2.dispose();
        }
        return img;
    }

    private void renderScene(Graphics2D g2, int canvasW, int canvasH) {
        g2.setColor(new Color(38, 40, 44));
        g2.fillRect(0, 0, canvasW, canvasH);

        int boardSize = Math.min(canvasW, canvasH);
        int ox = (canvasW - boardSize) / 2;
        int oy = (canvasH - boardSize) / 2;
        renderBoardAt(g2, ox, oy, boardSize);
    }

    private void renderBoardAt(Graphics2D g2, int ox, int oy, int boardSize) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        // 1. Draw board background (user's chessboard.png if available, else procedural classic board)
        if (sprites.boardImage != null) {
            g2.drawImage(sprites.boardImage, ox, oy, boardSize, boardSize, null);
        } else {
            drawProceduralBoard(g2, ox, oy, boardSize);
        }

        // 2. Highlight last move
        Move lastMove = game.getLastMove();
        if (lastMove != null) {
            fillSquare(g2, ox, oy, boardSize, lastMove.fromRow, lastMove.fromCol, new Color(65, 145, 245, 80));
            fillSquare(g2, ox, oy, boardSize, lastMove.toRow, lastMove.toCol, new Color(65, 145, 245, 110));
        }

        // 3. Highlight King in check
        if (game.getGameState() == ChessGame.GameState.CHECK || game.getGameState() == ChessGame.GameState.CHECKMATE) {
            int[] kingPos = game.findKing(game.getCurrentTurn());
            if (kingPos != null) {
                fillSquare(g2, ox, oy, boardSize, kingPos[0], kingPos[1], new Color(225, 35, 35, 145));
                drawSquareBorder(g2, ox, oy, boardSize, kingPos[0], kingPos[1], new Color(255, 70, 70), 3);
            }
        }

        // 4. Highlight selected square
        if (selectedRow != -1 && selectedCol != -1) {
            fillSquare(g2, ox, oy, boardSize, selectedRow, selectedCol, new Color(255, 208, 40, 125));
            drawSquareBorder(g2, ox, oy, boardSize, selectedRow, selectedCol, new Color(255, 200, 0), 3);
        }

        // 5. Draw all pieces (except currently dragged piece)
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece piece = game.getPiece(r, c);
                if (piece == null) {
                    continue;
                }
                if (dragging && didDrag && r == dragStartRow && c == dragStartCol) {
                    continue;
                }
                Rectangle rect = squareRect(ox, oy, boardSize, r, c);
                drawPiece(g2, piece, rect.x, rect.y, rect.width, rect.height);
            }
        }

        // 6. Draw legal move indicators
        for (Move move : legalMoves) {
            Rectangle rect = squareRect(ox, oy, boardSize, move.toRow, move.toCol);
            boolean isCapture = (game.getPiece(move.toRow, move.toCol) != null) || move.isEnPassant;
            if (isCapture) {
                int pad = Math.max(4, rect.width / 12);
                g2.setColor(new Color(235, 65, 55, 210));
                g2.setStroke(new BasicStroke(Math.max(3f, rect.width / 18f)));
                g2.drawOval(rect.x + pad, rect.y + pad, rect.width - pad * 2, rect.height - pad * 2);
                g2.setStroke(new BasicStroke(1f));
            } else if (sprites.targetImage != null) {
                int markerSize = (int) (rect.width * 0.42);
                int mx = rect.x + (rect.width - markerSize) / 2;
                int my = rect.y + (rect.height - markerSize) / 2;
                g2.drawImage(sprites.targetImage, mx, my, markerSize, markerSize, null);
            } else {
                int d = Math.max(12, rect.width / 3);
                g2.setColor(new Color(55, 195, 95, 190));
                g2.fillOval(rect.x + (rect.width - d) / 2, rect.y + (rect.height - d) / 2, d, d);
            }
        }

        // 7. Draw dragged piece on top following cursor
        if (dragging && didDrag && dragStartRow != -1) {
            Piece dragged = game.getPiece(dragStartRow, dragStartCol);
            if (dragged != null) {
                int sqSize = boardSize / 8;
                drawPiece(g2, dragged, dragPixelX - sqSize / 2, dragPixelY - sqSize / 2, sqSize, sqSize);
            }
        }
    }

    private Rectangle squareRect(int ox, int oy, int boardSize, int row, int col) {
        int x1 = ox + (col * boardSize) / 8;
        int y1 = oy + (row * boardSize) / 8;
        int x2 = ox + ((col + 1) * boardSize) / 8;
        int y2 = oy + ((row + 1) * boardSize) / 8;
        return new Rectangle(x1, y1, x2 - x1, y2 - y1);
    }

    private void fillSquare(Graphics2D g2, int ox, int oy, int boardSize, int row, int col, Color color) {
        Rectangle r = squareRect(ox, oy, boardSize, row, col);
        g2.setColor(color);
        g2.fillRect(r.x, r.y, r.width, r.height);
    }

    private void drawSquareBorder(Graphics2D g2, int ox, int oy, int boardSize, int row, int col, Color color, int strokeW) {
        Rectangle r = squareRect(ox, oy, boardSize, row, col);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(strokeW));
        g2.drawRect(r.x + strokeW / 2, r.y + strokeW / 2, r.width - strokeW, r.height - strokeW);
        g2.setStroke(new BasicStroke(1f));
    }

    private void drawProceduralBoard(Graphics2D g2, int ox, int oy, int boardSize) {
        Color light = new Color(236, 232, 222);
        Color dark = new Color(68, 72, 78);
        Font coordFont = new Font(Font.SANS_SERIF, Font.BOLD, Math.max(10, boardSize / 52));
        g2.setFont(coordFont);

        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Rectangle rect = squareRect(ox, oy, boardSize, r, c);
                boolean isLight = (r + c) % 2 == 0;
                g2.setColor(isLight ? light : dark);
                g2.fillRect(rect.x, rect.y, rect.width, rect.height);

                g2.setColor(isLight ? dark : light);
                if (c == 0) {
                    g2.drawString(String.valueOf(8 - r), rect.x + 4, rect.y + coordFont.getSize() + 2);
                }
                if (r == 7) {
                    String fileChar = String.valueOf((char) ('a' + c));
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(fileChar, rect.x + rect.width - fm.stringWidth(fileChar) - 4, rect.y + rect.height - 4);
                }
            }
        }
    }

    private void drawPiece(Graphics2D g2, Piece piece, int x, int y, int w, int h) {
        BufferedImage sprite = sprites.getPieceSprite(piece);
        if (sprite != null) {
            int pad = Math.max(2, w / 18);
            g2.drawImage(sprite, x + pad, y + pad, w - pad * 2, h - pad * 2, null);

            // Subtle corner letter badge so hand-drawn King vs Queen stay instantly distinguishable
            int badgeSize = Math.max(14, w / 5);
            int bx = x + w - badgeSize - 3;
            int by = y + 3;
            boolean isWhite = piece.GetPieceColor() == Piece.PieceColor.WHITE;
            g2.setColor(isWhite ? new Color(25, 25, 30, 215) : new Color(245, 243, 238, 230));
            g2.fillOval(bx, by, badgeSize, badgeSize);
            g2.setColor(isWhite ? new Color(245, 243, 238, 190) : new Color(25, 25, 30, 200));
            g2.drawOval(bx, by, badgeSize, badgeSize);
            g2.setColor(isWhite ? Color.WHITE : new Color(20, 22, 26));
            Font bf = new Font(Font.SANS_SERIF, Font.BOLD, Math.max(9, badgeSize - 5));
            g2.setFont(bf);
            FontMetrics fm = g2.getFontMetrics();
            String sym = piece.getShortSymbol();
            int tx = bx + (badgeSize - fm.stringWidth(sym)) / 2;
            int ty = by + (badgeSize - fm.getHeight()) / 2 + fm.getAscent();
            g2.drawString(sym, tx, ty);
        } else {
            drawFallbackPiece(g2, piece, x, y, w, h);
        }
    }

    private void drawFallbackPiece(Graphics2D g2, Piece piece, int x, int y, int w, int h) {
        boolean isWhite = piece.GetPieceColor() == Piece.PieceColor.WHITE;
        int pad = Math.max(8, w / 8);
        g2.setColor(isWhite ? new Color(250, 247, 238) : new Color(32, 34, 40));
        g2.fillOval(x + pad, y + pad, w - pad * 2, h - pad * 2);
        g2.setColor(isWhite ? new Color(25, 25, 25) : new Color(235, 232, 225));
        g2.setStroke(new BasicStroke(2.5f));
        g2.drawOval(x + pad, y + pad, w - pad * 2, h - pad * 2);
        g2.setStroke(new BasicStroke(1f));

        Font f = new Font(Font.SANS_SERIF, Font.BOLD, Math.max(16, w / 2));
        g2.setFont(f);
        FontMetrics fm = g2.getFontMetrics();
        String sym = piece.getShortSymbol();
        int tx = x + (w - fm.stringWidth(sym)) / 2;
        int ty = y + (h - fm.getHeight()) / 2 + fm.getAscent();
        g2.drawString(sym, tx, ty);
    }
}

//////////////////////////////////////////////////// Asset Loader & Silhouette Tinting

class SpriteStore {
    final BufferedImage boardImage;
    final BufferedImage targetImage;
    private final Map<String, BufferedImage> whiteSprites = new HashMap<>();
    private final Map<String, BufferedImage> blackSprites = new HashMap<>();

    SpriteStore() {
        List<File> searchDirs = buildSearchDirs();
        boardImage = loadRawImage(searchDirs, "chessboard.png");

        BufferedImage rawTarget = loadRawImage(searchDirs, "target.png");
        targetImage = (rawTarget != null) ? tintTarget(rawTarget) : null;

        String[] files = {"pawn.png", "king.png", "quen.png", "rook.png", "bish.png", "hors.png"};
        for (String name : files) {
            BufferedImage raw = loadRawImage(searchDirs, name);
            if (raw != null) {
                whiteSprites.put(name, renderOutlinedPiece(raw, true));
                blackSprites.put(name, renderOutlinedPiece(raw, false));
            }
        }
    }

    BufferedImage getPieceSprite(Piece piece) {
        String key = piece.getSpriteFilename();
        return (piece.GetPieceColor() == Piece.PieceColor.WHITE)
                ? whiteSprites.get(key)
                : blackSprites.get(key);
    }

    private List<File> buildSearchDirs() {
        List<File> dirs = new ArrayList<>();
        File cwd = new File(System.getProperty("user.dir", "."));
        dirs.add(cwd);
        dirs.add(new File(cwd, "graphics"));
        dirs.add(new File(cwd, "project02_chess"));
        dirs.add(new File(cwd, "project02_chess/graphics"));
        try {
            File codeLoc = new File(S28538Project02.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            File base = codeLoc.isFile() ? codeLoc.getParentFile() : codeLoc;
            for (int depth = 0; depth < 5 && base != null; depth++) {
                dirs.add(base);
                dirs.add(new File(base, "graphics"));
                base = base.getParentFile();
            }
        } catch (URISyntaxException | SecurityException ignored) {
        }
        return dirs;
    }

    private BufferedImage loadRawImage(List<File> dirs, String filename) {
        for (File dir : dirs) {
            File candidate = new File(dir, filename);
            if (candidate.isFile()) {
                try {
                    return ImageIO.read(candidate);
                } catch (IOException ignored) {
                }
            }
        }
        return null;
    }

    private BufferedImage tintTarget(BufferedImage src) {
        int w = src.getWidth();
        int h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int argb = src.getRGB(x, y);
                int a = (argb >>> 24) & 0xFF;
                if (a > 20) {
                    int outAlpha = (int) (a * 0.72);
                    out.setRGB(x, y, (outAlpha << 24) | (46 << 16) | (196 << 8) | 92);
                }
            }
        }
        return out;
    }

    /**
     * Converts the black-silhouette PNG into a crisp high-contrast White or Black piece
     * with a contrasting outer halo so every piece stands out clearly on both light and dark squares.
     */
    private BufferedImage renderOutlinedPiece(BufferedImage src, boolean isWhite) {
        int w = src.getWidth();
        int h = src.getHeight();
        boolean[][] opaque = new boolean[h][w];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int a = (src.getRGB(x, y) >>> 24) & 0xFF;
                opaque[y][x] = a >= 110;
            }
        }

        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int radius = 4;
        int outlineRgb = isWhite ? 0xFF14161A : 0xFFF2EFE8;

        for (int y = 0; y < h; y++) {
            double t = (double) y / Math.max(1, h - 1);
            int fillRgb;
            if (isWhite) {
                int r = (int) (255 - 24 * t);
                int g = (int) (252 - 28 * t);
                int b = (int) (244 - 36 * t);
                fillRgb = (0xFF << 24) | (r << 16) | (g << 8) | b;
            } else {
                int r = (int) (54 - 32 * t);
                int g = (int) (58 - 34 * t);
                int b = (int) (68 - 40 * t);
                fillRgb = (0xFF << 24) | (r << 16) | (g << 8) | b;
            }

            for (int x = 0; x < w; x++) {
                if (opaque[y][x]) {
                    out.setRGB(x, y, fillRgb);
                } else {
                    boolean nearOpaque = false;
                    outer:
                    for (int dy = -radius; dy <= radius; dy++) {
                        int ny = y + dy;
                        if (ny < 0 || ny >= h) continue;
                        for (int dx = -radius; dx <= radius; dx++) {
                            if (dx * dx + dy * dy > radius * radius) continue;
                            int nx = x + dx;
                            if (nx >= 0 && nx < w && opaque[ny][nx]) {
                                nearOpaque = true;
                                break outer;
                            }
                        }
                    }
                    if (nearOpaque) {
                        out.setRGB(x, y, outlineRgb);
                    }
                }
            }
        }
        return out;
    }
}

//////////////////////////////////////////////////// Move & Chess Game Engine

class Move {
    final int fromRow;
    final int fromCol;
    final int toRow;
    final int toCol;
    final boolean isDoublePawnPush;
    final boolean isEnPassant;
    final boolean isPromotion;
    final boolean isCastleKingside;
    final boolean isCastleQueenside;

    Move(int fromRow, int fromCol, int toRow, int toCol) {
        this(fromRow, fromCol, toRow, toCol, false, false, false, false, false);
    }

    Move(int fromRow, int fromCol, int toRow, int toCol,
         boolean isDoublePawnPush, boolean isEnPassant, boolean isPromotion,
         boolean isCastleKingside, boolean isCastleQueenside) {
        this.fromRow = fromRow;
        this.fromCol = fromCol;
        this.toRow = toRow;
        this.toCol = toCol;
        this.isDoublePawnPush = isDoublePawnPush;
        this.isEnPassant = isEnPassant;
        this.isPromotion = isPromotion;
        this.isCastleKingside = isCastleKingside;
        this.isCastleQueenside = isCastleQueenside;
    }
}

class ChessGame {
    public enum GameState {
        IN_PROGRESS, CHECK, CHECKMATE, STALEMATE
    }

    private Piece[][] board = new Piece[8][8];
    private Piece.PieceColor currentTurn = Piece.PieceColor.WHITE;
    private int enPassantRow = -1;
    private int enPassantCol = -1;
    private Move lastMove = null;
    private GameState gameState = GameState.IN_PROGRESS;
    private Piece.PieceColor winner = null;

    public void initializeBoard() {
        board = new Piece[8][8];
        board[0] = new Piece[]{
                new Rook(Piece.PieceColor.BLACK), new Horsey(Piece.PieceColor.BLACK),
                new Bishop(Piece.PieceColor.BLACK), new Queen(Piece.PieceColor.BLACK),
                new King(Piece.PieceColor.BLACK), new Bishop(Piece.PieceColor.BLACK),
                new Horsey(Piece.PieceColor.BLACK), new Rook(Piece.PieceColor.BLACK)
        };
        for (int c = 0; c < 8; c++) {
            board[1][c] = new Pawn(Piece.PieceColor.BLACK);
            board[6][c] = new Pawn(Piece.PieceColor.WHITE);
        }
        board[7] = new Piece[]{
                new Rook(Piece.PieceColor.WHITE), new Horsey(Piece.PieceColor.WHITE),
                new Bishop(Piece.PieceColor.WHITE), new Queen(Piece.PieceColor.WHITE),
                new King(Piece.PieceColor.WHITE), new Bishop(Piece.PieceColor.WHITE),
                new Horsey(Piece.PieceColor.WHITE), new Rook(Piece.PieceColor.WHITE)
        };
        currentTurn = Piece.PieceColor.WHITE;
        enPassantRow = -1;
        enPassantCol = -1;
        lastMove = null;
        updateGameState();
    }

    public void loadBoard(Piece[][] loadedBoard) {
        board = new Piece[8][8];
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = loadedBoard[r][c];
                if (p != null) {
                    Piece copy = p.copy();
                    // Infer initial hasMoved conservatively for castling eligibility
                    boolean onStartSquare = false;
                    int homeRow = (copy.GetPieceColor() == Piece.PieceColor.WHITE) ? 7 : 0;
                    if (copy instanceof King && r == homeRow && c == 4) {
                        onStartSquare = true;
                    } else if (copy instanceof Rook && r == homeRow && (c == 0 || c == 7)) {
                        onStartSquare = true;
                    }
                    copy.setHasMoved(!onStartSquare);
                    board[r][c] = copy;
                }
            }
        }
        currentTurn = Piece.PieceColor.WHITE;
        enPassantRow = -1;
        enPassantCol = -1;
        lastMove = null;
        updateGameState();
    }

    public Piece[][] getBoard() {
        return board;
    }

    public Piece getPiece(int row, int col) {
        if (!inBounds(row, col)) {
            return null;
        }
        return board[row][col];
    }

    public Piece.PieceColor getCurrentTurn() {
        return currentTurn;
    }

    public void setCurrentTurn(Piece.PieceColor color) {
        this.currentTurn = color;
        updateGameState();
    }

    public void switchTurn() {
        this.currentTurn = currentTurn.opposite();
        updateGameState();
    }

    public int getEnPassantRow() {
        return enPassantRow;
    }

    public int getEnPassantCol() {
        return enPassantCol;
    }

    public Move getLastMove() {
        return lastMove;
    }

    public GameState getGameState() {
        return gameState;
    }

    public Piece.PieceColor getWinner() {
        return winner;
    }

    public boolean isGameOver() {
        return gameState == GameState.CHECKMATE || gameState == GameState.STALEMATE;
    }

    public static boolean inBounds(int row, int col) {
        return row >= 0 && row < 8 && col >= 0 && col < 8;
    }

    public int[] findKing(Piece.PieceColor color) {
        return findKing(board, color);
    }

    public static int[] findKing(Piece[][] b, Piece.PieceColor color) {
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                Piece p = b[r][c];
                if (p != null && p.IsCheckable() && p.GetPieceColor() == color) {
                    return new int[]{r, c};
                }
            }
        }
        return null;
    }

    public boolean isSquareAttacked(int targetRow, int targetCol, Piece.PieceColor attackerColor) {
        return isSquareAttacked(board, targetRow, targetCol, attackerColor);
    }

    public static boolean isSquareAttacked(Piece[][] b, int targetRow, int targetCol, Piece.PieceColor attackerColor) {
        // 1. Pawn attacks
        // White pawns move upward (row - 1), so a white pawn attacking (targetRow, targetCol) stands at (targetRow + 1, targetCol +- 1)
        // Black pawns move downward (row + 1), so a black pawn attacking (targetRow, targetCol) stands at (targetRow - 1, targetCol +- 1)
        int pawnSourceRow = (attackerColor == Piece.PieceColor.WHITE) ? targetRow + 1 : targetRow - 1;
        for (int dc : new int[]{-1, 1}) {
            int pc = targetCol + dc;
            if (inBounds(pawnSourceRow, pc)) {
                Piece p = b[pawnSourceRow][pc];
                if (p instanceof Pawn && p.GetPieceColor() == attackerColor) {
                    return true;
                }
            }
        }

        // 2. Knight attacks
        int[][] knightOffsets = {{-2, -1}, {-2, 1}, {-1, -2}, {-1, 2}, {1, -2}, {1, 2}, {2, -1}, {2, 1}};
        for (int[] off : knightOffsets) {
            int nr = targetRow + off[0];
            int nc = targetCol + off[1];
            if (inBounds(nr, nc)) {
                Piece p = b[nr][nc];
                if (p instanceof Horsey && p.GetPieceColor() == attackerColor) {
                    return true;
                }
            }
        }

        // 3. Orthogonal sliding (Rook / Queen)
        int[][] orthoDirs = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};
        for (int[] d : orthoDirs) {
            int r = targetRow + d[0];
            int c = targetCol + d[1];
            while (inBounds(r, c)) {
                Piece p = b[r][c];
                if (p != null) {
                    if (p.GetPieceColor() == attackerColor && (p instanceof Rook || p instanceof Queen)) {
                        return true;
                    }
                    break;
                }
                r += d[0];
                c += d[1];
            }
        }

        // 4. Diagonal sliding (Bishop / Queen)
        int[][] diagDirs = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};
        for (int[] d : diagDirs) {
            int r = targetRow + d[0];
            int c = targetCol + d[1];
            while (inBounds(r, c)) {
                Piece p = b[r][c];
                if (p != null) {
                    if (p.GetPieceColor() == attackerColor && (p instanceof Bishop || p instanceof Queen)) {
                        return true;
                    }
                    break;
                }
                r += d[0];
                c += d[1];
            }
        }

        // 5. Adjacent King attacks
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int kr = targetRow + dr;
                int kc = targetCol + dc;
                if (inBounds(kr, kc)) {
                    Piece p = b[kr][kc];
                    if (p instanceof King && p.GetPieceColor() == attackerColor) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public static boolean isInCheck(Piece[][] b, Piece.PieceColor color) {
        int[] kingPos = findKing(b, color);
        if (kingPos == null) {
            return false;
        }
        return isSquareAttacked(b, kingPos[0], kingPos[1], color.opposite());
    }

    public boolean isInCheck(Piece.PieceColor color) {
        return isInCheck(board, color);
    }

    public List<Move> getLegalMoves(int row, int col) {
        Piece piece = getPiece(row, col);
        if (piece == null || piece.GetPieceColor() != currentTurn) {
            return Collections.emptyList();
        }
        List<Move> pseudo = piece.getPseudoLegalMoves(this, row, col);
        List<Move> legal = new ArrayList<>();
        for (Move move : pseudo) {
            Piece[][] simulated = simulateMove(board, move, null);
            if (!isInCheck(simulated, piece.GetPieceColor())) {
                legal.add(move);
            }
        }
        return legal;
    }

    public boolean hasAnyLegalMoves(Piece.PieceColor color) {
        Piece.PieceColor savedTurn = currentTurn;
        currentTurn = color;
        try {
            for (int r = 0; r < 8; r++) {
                for (int c = 0; c < 8; c++) {
                    Piece p = board[r][c];
                    if (p != null && p.GetPieceColor() == color && !getLegalMoves(r, c).isEmpty()) {
                        return true;
                    }
                }
            }
            return false;
        } finally {
            currentTurn = savedTurn;
        }
    }

    private Piece[][] simulateMove(Piece[][] src, Move move, Piece promotionPiece) {
        Piece[][] copy = new Piece[8][8];
        for (int r = 0; r < 8; r++) {
            System.arraycopy(src[r], 0, copy[r], 0, 8);
        }
        Piece moving = copy[move.fromRow][move.fromCol];
        copy[move.fromRow][move.fromCol] = null;
        if (move.isEnPassant) {
            copy[move.fromRow][move.toCol] = null;
        }
        if (move.isCastleKingside) {
            copy[move.fromRow][5] = copy[move.fromRow][7];
            copy[move.fromRow][7] = null;
        } else if (move.isCastleQueenside) {
            copy[move.fromRow][3] = copy[move.fromRow][0];
            copy[move.fromRow][0] = null;
        }
        if (move.isPromotion) {
            copy[move.toRow][move.toCol] = (promotionPiece != null) ? promotionPiece : new Queen(moving.GetPieceColor());
        } else {
            copy[move.toRow][move.toCol] = moving;
        }
        return copy;
    }

    public void applyMove(Move move, Piece promotionPiece) {
        Piece moving = board[move.fromRow][move.fromCol];
        if (moving == null) {
            return;
        }

        board[move.fromRow][move.fromCol] = null;
        if (move.isEnPassant) {
            board[move.fromRow][move.toCol] = null;
        }
        if (move.isCastleKingside) {
            Piece rook = board[move.fromRow][7];
            board[move.fromRow][5] = rook;
            board[move.fromRow][7] = null;
            if (rook != null) {
                rook.setHasMoved(true);
            }
        } else if (move.isCastleQueenside) {
            Piece rook = board[move.fromRow][0];
            board[move.fromRow][3] = rook;
            board[move.fromRow][0] = null;
            if (rook != null) {
                rook.setHasMoved(true);
            }
        }

        if (move.isPromotion) {
            Piece promoted = (promotionPiece != null) ? promotionPiece : new Queen(moving.GetPieceColor());
            promoted.setHasMoved(true);
            board[move.toRow][move.toCol] = promoted;
        } else {
            moving.setHasMoved(true);
            board[move.toRow][move.toCol] = moving;
        }

        if (move.isDoublePawnPush) {
            enPassantRow = (move.fromRow + move.toRow) / 2;
            enPassantCol = move.fromCol;
        } else {
            enPassantRow = -1;
            enPassantCol = -1;
        }

        lastMove = move;
        currentTurn = currentTurn.opposite();
        updateGameState();
    }

    public boolean tryMove(int fromRow, int fromCol, int toRow, int toCol, Piece promotionPiece) {
        List<Move> moves = getLegalMoves(fromRow, fromCol);
        for (Move m : moves) {
            if (m.toRow == toRow && m.toCol == toCol) {
                applyMove(m, promotionPiece);
                return true;
            }
        }
        return false;
    }

    private void updateGameState() {
        boolean inCheck = isInCheck(board, currentTurn);
        boolean hasMoves = hasAnyLegalMoves(currentTurn);
        if (!hasMoves) {
            if (inCheck) {
                gameState = GameState.CHECKMATE;
                winner = currentTurn.opposite();
            } else {
                gameState = GameState.STALEMATE;
                winner = null;
            }
        } else if (inCheck) {
            gameState = GameState.CHECK;
            winner = null;
        } else {
            gameState = GameState.IN_PROGRESS;
            winner = null;
        }
    }
}

//////////////////////////////////////////////////// Abstract Piece & Subclasses

abstract class Piece {
    private final PieceColor pieceColor;
    private boolean hasMoved = false;

    protected Piece(PieceColor pieceColor) {
        this.pieceColor = pieceColor;
    }

    public enum PieceColor {
        BLACK("Black"), WHITE("White");
        private final String pieceColorString;

        PieceColor(String color) {
            this.pieceColorString = color;
        }

        public PieceColor opposite() {
            return (this == WHITE) ? BLACK : WHITE;
        }

        @Override
        public String toString() {
            return pieceColorString;
        }
    }

    public PieceColor GetPieceColor() {
        return pieceColor;
    }

    public boolean hasMoved() {
        return hasMoved;
    }

    public void setHasMoved(boolean hasMoved) {
        this.hasMoved = hasMoved;
    }

    public abstract int getBinaryCode();

    public abstract String getPieceTypeName();

    public abstract String getSpriteFilename();

    public abstract String getShortSymbol();

    public abstract List<Move> getPseudoLegalMoves(ChessGame game, int row, int col);

    public abstract Piece copy();

    public String PieceLabel() {
        return pieceColor.toString() + " " + getPieceTypeName();
    }

    public boolean IsCheckable() {
        return false;
    }

    @Override
    public String toString() {
        return getPieceTypeName();
    }

    protected List<Move> getSlidingMoves(ChessGame game, int row, int col, int[][] directions) {
        List<Move> moves = new ArrayList<>();
        for (int[] dir : directions) {
            int r = row + dir[0];
            int c = col + dir[1];
            while (ChessGame.inBounds(r, c)) {
                Piece target = game.getPiece(r, c);
                if (target == null) {
                    moves.add(new Move(row, col, r, c));
                } else {
                    if (target.GetPieceColor() != GetPieceColor()) {
                        moves.add(new Move(row, col, r, c));
                    }
                    break;
                }
                r += dir[0];
                c += dir[1];
            }
        }
        return moves;
    }
}

class King extends Piece {
    public King(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public int getBinaryCode() {
        return 1;
    }

    @Override
    public String getPieceTypeName() {
        return "King";
    }

    @Override
    public String getSpriteFilename() {
        return "king.png";
    }

    @Override
    public String getShortSymbol() {
        return "K";
    }

    @Override
    public boolean IsCheckable() {
        return true;
    }

    @Override
    public Piece copy() {
        King k = new King(GetPieceColor());
        k.setHasMoved(hasMoved());
        return k;
    }

    @Override
    public List<Move> getPseudoLegalMoves(ChessGame game, int row, int col) {
        List<Move> moves = new ArrayList<>();
        for (int dr = -1; dr <= 1; dr++) {
            for (int dc = -1; dc <= 1; dc++) {
                if (dr == 0 && dc == 0) continue;
                int nr = row + dr;
                int nc = col + dc;
                if (ChessGame.inBounds(nr, nc)) {
                    Piece target = game.getPiece(nr, nc);
                    if (target == null || target.GetPieceColor() != GetPieceColor()) {
                        moves.add(new Move(row, col, nr, nc));
                    }
                }
            }
        }

        // Castling
        int homeRow = (GetPieceColor() == PieceColor.WHITE) ? 7 : 0;
        PieceColor enemy = GetPieceColor().opposite();
        if (!hasMoved() && row == homeRow && col == 4 && !game.isSquareAttacked(row, col, enemy)) {
            // Kingside
            Piece kRook = game.getPiece(homeRow, 7);
            if (kRook instanceof Rook && kRook.GetPieceColor() == GetPieceColor() && !kRook.hasMoved()
                    && game.getPiece(homeRow, 5) == null && game.getPiece(homeRow, 6) == null
                    && !game.isSquareAttacked(homeRow, 5, enemy)
                    && !game.isSquareAttacked(homeRow, 6, enemy)) {
                moves.add(new Move(row, col, homeRow, 6, false, false, false, true, false));
            }
            // Queenside
            Piece qRook = game.getPiece(homeRow, 0);
            if (qRook instanceof Rook && qRook.GetPieceColor() == GetPieceColor() && !qRook.hasMoved()
                    && game.getPiece(homeRow, 1) == null && game.getPiece(homeRow, 2) == null && game.getPiece(homeRow, 3) == null
                    && !game.isSquareAttacked(homeRow, 3, enemy)
                    && !game.isSquareAttacked(homeRow, 2, enemy)) {
                moves.add(new Move(row, col, homeRow, 2, false, false, false, false, true));
            }
        }
        return moves;
    }
}

class Queen extends Piece {
    private static final int[][] DIRS = {
            {-1, 0}, {1, 0}, {0, -1}, {0, 1},
            {-1, -1}, {-1, 1}, {1, -1}, {1, 1}
    };

    public Queen(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public int getBinaryCode() {
        return 2;
    }

    @Override
    public String getPieceTypeName() {
        return "Queen";
    }

    @Override
    public String getSpriteFilename() {
        return "quen.png";
    }

    @Override
    public String getShortSymbol() {
        return "Q";
    }

    @Override
    public Piece copy() {
        Queen q = new Queen(GetPieceColor());
        q.setHasMoved(hasMoved());
        return q;
    }

    @Override
    public List<Move> getPseudoLegalMoves(ChessGame game, int row, int col) {
        return getSlidingMoves(game, row, col, DIRS);
    }
}

class Rook extends Piece {
    private static final int[][] DIRS = {{-1, 0}, {1, 0}, {0, -1}, {0, 1}};

    public Rook(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public int getBinaryCode() {
        return 3;
    }

    @Override
    public String getPieceTypeName() {
        return "Rook";
    }

    @Override
    public String getSpriteFilename() {
        return "rook.png";
    }

    @Override
    public String getShortSymbol() {
        return "R";
    }

    @Override
    public Piece copy() {
        Rook r = new Rook(GetPieceColor());
        r.setHasMoved(hasMoved());
        return r;
    }

    @Override
    public List<Move> getPseudoLegalMoves(ChessGame game, int row, int col) {
        return getSlidingMoves(game, row, col, DIRS);
    }
}

class Bishop extends Piece {
    private static final int[][] DIRS = {{-1, -1}, {-1, 1}, {1, -1}, {1, 1}};

    public Bishop(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public int getBinaryCode() {
        return 4;
    }

    @Override
    public String getPieceTypeName() {
        return "Bishop";
    }

    @Override
    public String getSpriteFilename() {
        return "bish.png";
    }

    @Override
    public String getShortSymbol() {
        return "B";
    }

    @Override
    public Piece copy() {
        Bishop b = new Bishop(GetPieceColor());
        b.setHasMoved(hasMoved());
        return b;
    }

    @Override
    public List<Move> getPseudoLegalMoves(ChessGame game, int row, int col) {
        return getSlidingMoves(game, row, col, DIRS);
    }
}

class Horsey extends Piece {
    private static final int[][] OFFSETS = {
            {-2, -1}, {-2, 1}, {-1, -2}, {-1, 2},
            {1, -2}, {1, 2}, {2, -1}, {2, 1}
    };

    public Horsey(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public int getBinaryCode() {
        return 5;
    }

    @Override
    public String getPieceTypeName() {
        return "Knight";
    }

    @Override
    public String getSpriteFilename() {
        return "hors.png";
    }

    @Override
    public String getShortSymbol() {
        return "N";
    }

    @Override
    public Piece copy() {
        Horsey n = new Horsey(GetPieceColor());
        n.setHasMoved(hasMoved());
        return n;
    }

    @Override
    public List<Move> getPseudoLegalMoves(ChessGame game, int row, int col) {
        List<Move> moves = new ArrayList<>();
        for (int[] off : OFFSETS) {
            int nr = row + off[0];
            int nc = col + off[1];
            if (ChessGame.inBounds(nr, nc)) {
                Piece target = game.getPiece(nr, nc);
                if (target == null || target.GetPieceColor() != GetPieceColor()) {
                    moves.add(new Move(row, col, nr, nc));
                }
            }
        }
        return moves;
    }
}

class Pawn extends Piece {
    public Pawn(PieceColor pieceColor) {
        super(pieceColor);
    }

    @Override
    public int getBinaryCode() {
        return 0;
    }

    @Override
    public String getPieceTypeName() {
        return "Pawn";
    }

    @Override
    public String getSpriteFilename() {
        return "pawn.png";
    }

    @Override
    public String getShortSymbol() {
        return "P";
    }

    @Override
    public Piece copy() {
        Pawn p = new Pawn(GetPieceColor());
        p.setHasMoved(hasMoved());
        return p;
    }

    @Override
    public List<Move> getPseudoLegalMoves(ChessGame game, int row, int col) {
        List<Move> moves = new ArrayList<>();
        int dir = (GetPieceColor() == PieceColor.WHITE) ? -1 : 1;
        int startRow = (GetPieceColor() == PieceColor.WHITE) ? 6 : 1;
        int promoRow = (GetPieceColor() == PieceColor.WHITE) ? 0 : 7;

        int oneStepRow = row + dir;
        if (ChessGame.inBounds(oneStepRow, col) && game.getPiece(oneStepRow, col) == null) {
            boolean promo = (oneStepRow == promoRow);
            moves.add(new Move(row, col, oneStepRow, col, false, false, promo, false, false));

            int twoStepRow = row + 2 * dir;
            if (row == startRow && ChessGame.inBounds(twoStepRow, col) && game.getPiece(twoStepRow, col) == null) {
                moves.add(new Move(row, col, twoStepRow, col, true, false, false, false, false));
            }
        }

        // Diagonal captures + en passant
        for (int dc : new int[]{-1, 1}) {
            int tc = col + dc;
            if (!ChessGame.inBounds(oneStepRow, tc)) {
                continue;
            }
            Piece target = game.getPiece(oneStepRow, tc);
            if (target != null && target.GetPieceColor() != GetPieceColor()) {
                boolean promo = (oneStepRow == promoRow);
                moves.add(new Move(row, col, oneStepRow, tc, false, false, promo, false, false));
            } else if (oneStepRow == game.getEnPassantRow() && tc == game.getEnPassantCol()) {
                Piece sidePawn = game.getPiece(row, tc);
                if (sidePawn instanceof Pawn && sidePawn.GetPieceColor() != GetPieceColor()) {
                    moves.add(new Move(row, col, oneStepRow, tc, false, true, false, false, false));
                }
            }
        }
        return moves;
    }
}

/*
 * Binary Saving and Loading (2 bytes / 12-bit packed per piece)
 *
 * Encodes each non-empty piece on the chessboard into 2 bytes (16 bits, big-endian bit order):
 *
 *   Byte 0: [P2 P1 P0 | X3 X2 X1 X0 | Y3]
 *   Byte 1: [Y2 Y1 Y0 | C  | 0  0  0  0 ]
 *
 *   - P (3 bits, bits 15..13): piece type (0=Pawn, 1=King, 2=Queen, 3=Rook, 4=Bishop, 5=Knight)
 *   - X (4 bits, bits 12..9):  horizontal position 1..8 (col + 1)
 *   - Y (4 bits, bits 8..5):   vertical position 1..8 (row + 1)
 *   - C (1 bit,  bit  4):      color (0=White, 1=Black)
 *   - padding (4 bits, bits 3..0): 0000
 */
class ChessboardIO {

    public int savePositionToFile(Piece[][] chessboardPosition, String filename) throws IOException {
        int pieceCount = 0;
        try (OutputStream out = new BufferedOutputStream(new FileOutputStream(filename))) {
            for (int row = 0; row < 8; row++) {
                for (int col = 0; col < 8; col++) {
                    Piece piece = chessboardPosition[row][col];
                    if (piece != null) {
                        int packed = encodePieceRecord(piece, row, col);
                        out.write((packed >>> 8) & 0xFF);
                        out.write(packed & 0xFF);
                        pieceCount++;
                    }
                }
            }
        }
        return pieceCount;
    }

    public Piece[][] loadPositionFromFile(String filename) throws IOException {
        Piece[][] readChessboardPosition = new Piece[8][8];

        try (InputStream in = new BufferedInputStream(new FileInputStream(filename))) {
            int recordIndex = 0;
            int b0 = in.read();
            while (b0 != -1) {
                int b1 = in.read();
                if (b1 == -1) {
                    throw new IOException("Corrupted save file: unexpected end of file (odd byte count).");
                }

                int packed = ((b0 & 0xFF) << 8) | (b1 & 0xFF);
                int readPiece = (packed >>> 13) & 0b111;
                int readPosHor = (packed >>> 9) & 0b1111;
                int readPosVer = (packed >>> 5) & 0b1111;
                int readColor = (packed >>> 4) & 0b1;

                if (readPiece > 5) {
                    throw new IOException("Invalid piece code (" + readPiece + ") at record #" + recordIndex + ".");
                }
                if (readPosHor < 1 || readPosHor > 8 || readPosVer < 1 || readPosVer > 8) {
                    throw new IOException("Invalid board coordinates (col=" + readPosHor + ", row=" + readPosVer + ") at record #" + recordIndex + ".");
                }

                int row = readPosVer - 1;
                int col = readPosHor - 1;
                if (readChessboardPosition[row][col] != null) {
                    throw new IOException("Duplicate piece at square (col=" + readPosHor + ", row=" + readPosVer + ") at record #" + recordIndex + ".");
                }
                readChessboardPosition[row][col] = intToPieceWColor(readPiece, readColor);

                recordIndex++;
                b0 = in.read();
            }
        }
        return readChessboardPosition;
    }

    public int encodePieceRecord(Piece piece, int row, int col) {
        int pieceCode = PieceToInt(piece) & 0b111;
        int posHor = (col + 1) & 0b1111;
        int posVer = (row + 1) & 0b1111;
        int colorBit = PieceColorToInt(piece) & 0b1;
        return (pieceCode << 13) | (posHor << 9) | (posVer << 5) | (colorBit << 4);
    }

    public int PieceColorToInt(Piece piece) {
        return (piece.GetPieceColor() == Piece.PieceColor.WHITE) ? 0 : 1;
    }

    public int PieceToInt(Piece piece) {
        return piece.getBinaryCode();
    }

    public Piece intToPieceWColor(int pieceNum, int colorNum) throws IOException {
        Piece.PieceColor readColor = (colorNum == 0) ? Piece.PieceColor.WHITE : Piece.PieceColor.BLACK;
        switch (pieceNum) {
            case 0: return new Pawn(readColor);
            case 1: return new King(readColor);
            case 2: return new Queen(readColor);
            case 3: return new Rook(readColor);
            case 4: return new Bishop(readColor);
            case 5: return new Horsey(readColor);
            default: throw new IOException("Unknown piece code: " + pieceNum);
        }
    }
}
