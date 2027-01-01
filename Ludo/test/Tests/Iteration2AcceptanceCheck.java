package Tests;

import java.awt.Window;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import javax.swing.JButton;
import javax.swing.SwingUtilities;

import Controller.QuestionController;
import Controller.TurnManager;
import Model.BoardCreator;
import Model.EasyBoardCreator;
import Model.ExcelQuestionAdapter;
import Model.GameBoard;
import Model.GameConfiguration;
import Model.GameObserver;
import Model.GameResult;
import Model.GameResultCsvWriter;
import Model.GameState;
import Model.GameState.BoardPathId;
import Model.GameState.PieceZone;
import Model.MediumBoardCreator;
import Model.ObserverSupport;
import Model.Piece;
import Model.PieceMovement;
import Model.Player;
import Model.Question;
import Model.QuestionRepository;
import Model.QuestionService;
import Model.Square;
import Model.SquareType;
import Model.SurpriseManager;
import Model.SurpriseStrategy;
import View.BoardPanel;
import View.DicePanel;
import View.GameSidebarPanel;
import View.QuestionDialog;

/**
 * Iteration 2 acceptance and regression suite (US06-US11 and design patterns).
 * Runs existing project checks and reconstructed checks from the PO review.
 * No JUnit. Every child JVM has an isolated working directory.
 * Optional program argument: absolute path to the final question_Panda.xlsx.
 * This does not replace manual gameplay or executable acceptance.
 */
public final class Iteration2AcceptanceCheck {
    private static final String SELF = Iteration2AcceptanceCheck.class.getName();
    private static final String BANK = "question_Panda.xlsx";
    private static final String HEADER = "gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),"
            + "1st_place_name,2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)";
    private static int assertions;
    private record Test(String name, String main, List<String> args) { }
    private static Test existing(String name) {
        return new Test(name, "Tests." + name, List.of());
    }
    private static Test probe(String name) {
        return new Test(name, SELF, List.of("--probe", name));
    }
    public static void main(String[] args) throws Exception {
        if (args.length == 2 && args[0].equals("--probe")) {
            // Explicit exit ensures an EDT failure cannot be mistaken for success.
            try {
                switch (args[1]) {
                    case "US06" -> captureAndBlock();
                    case "US07" -> homeAndFinish();
                    case "US08" -> boostAndZero();
                    case "US09" -> questionBank();
                    case "QuestionUI" -> SwingUtilities.invokeAndWait(() -> {
                        try { questionUI(); } catch (Exception e) { throw new RuntimeException(e); }
                    });
                    case "US11" -> history();
                    case "DesignPatterns" -> patterns();
                    default -> throw new IllegalArgumentException("Unknown probe: " + args[1]);
                }
                System.out.println("PASS: " + args[1] + " / " + assertions + " assertions");
                System.exit(0);
            } catch (Throwable failure) {
                failure.printStackTrace();
                System.exit(1);
            }
            return;
        }
        if (args.length > 1) throw new IllegalArgumentException("Supply at most one question bank path");
        Path bank = locateBank(args);
        System.out.println("Question bank: " + bank);
        List<Test> tests = List.of(
                // US06: capture, protection, Double Block and backward movement.
                existing("PieceMovementSmokeTest"), existing("DoubleBlockBreakCheck"),
                existing("BackwardMovementCheck"), probe("US06"),
                // US07: exact finish, rankings and completed-game integration.
                existing("GameRankingCheck"), existing("GameCompletionIntegrationCheck"),
                new Test("GameEndDialogSmokeTest", "Tests.GameEndDialogSmokeTest", List.of("--auto")),
                probe("US07"),
                // US08: boards, dice, movement and pending roll state.
                existing("BoardModelCheck"), existing("MediumBoardModelCheck"),
                existing("DiceModelCheck"), existing("PendingDiceStateCheck"),
                existing("MediumMovementCheck"), probe("US08"),
                // US09: questions, answers, movement, and real feedback dialog.
                existing("ExcelConnectionSmokeTest"), existing("ExcelQuestionAdapterSmokeTest"),
                existing("ExcelInvalidDataTest"), existing("QuestionSmokeTest"),
                existing("QuestionServiceSmokeTest"), existing("QuestionSquareTypeSmokeTest"),
                existing("QuestionSquarePlacementSmokeTest"), existing("QuestionCaptureSmokeTest"),
                existing("QuestionMovementSmokeTest"), probe("US09"), probe("QuestionUI"),
                // US10: include the three post-fix checks already added to the project.
                existing("SurpriseAndTurnManagerTest"), existing("MoveOpponentBackAcceptanceCheck"),
                existing("ChainedTurnAcceptanceCheck"), existing("ChainedSurpriseIntegrationCheck"),
                // US11: result data, persistence, restart and failure handling.
                existing("GameResultSmokeTest"), existing("GameResultCsvWriterSmokeTest"),
                existing("GameResultIdSmokeTest"),
                new Test("GameResultRestartSmokeTest (first)", "Tests.GameResultRestartSmokeTest", List.of()),
                new Test("GameResultRestartSmokeTest (second)", "Tests.GameResultRestartSmokeTest", List.of()),
                existing("HistorySaveWarningCheck"), probe("US11"),
                // Design patterns and Observer integration.
                existing("ObserverCheck"), existing("TurnObserverCheck"),
                existing("TurnUIObserverCheck"), existing("GameStateObserverCheck"),
                existing("BoardObserverCheck"), probe("DesignPatterns")
        );
        String java = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        String[] entries = System.getProperty("java.class.path").split(Pattern.quote(File.pathSeparator), -1);
        for (int i = 0; i < entries.length; i++) {
            entries[i] = Path.of(entries[i]).toAbsolutePath().normalize().toString();
        }
        String cp = String.join(File.pathSeparator, entries);
        Path temp = Files.createTempDirectory("panda-itr2-acceptance-");
        List<String> failed = new ArrayList<>();
        try {
            // Support both the former parent-relative bank path and local bank paths.
            Files.copy(bank, temp.resolve(BANK));
            for (int i = 0; i < tests.size(); i++) {
                Test test = tests.get(i);
                boolean restart = test.main().equals("Tests.GameResultRestartSmokeTest");
                Path work = Files.createDirectories(temp.resolve(restart ? "restart" : "case-" + i));
                if (!Files.exists(work.resolve(BANK))) Files.copy(bank, work.resolve(BANK));
                System.out.println("\n=== " + test.name() + " ===");
                List<String> command = new ArrayList<>(List.of(java, "-ea", "-cp", cp, test.main()));
                command.addAll(test.args());
                Process process = new ProcessBuilder(command).directory(work.toFile()).inheritIO().start();
                try {
                    if (!process.waitFor(120, TimeUnit.SECONDS)) {
                        failed.add(test.name() + " (timeout)");
                    } else if (process.exitValue() != 0) {
                        failed.add(test.name() + " (exit " + process.exitValue() + ")");
                    } else {
                        System.out.println("SUITE PASS: " + test.name());
                    }
                } finally {
                    if (process.isAlive()) {
                        process.descendants().forEach(ProcessHandle::destroyForcibly);
                        process.destroyForcibly();
                        process.waitFor();
                    }
                }
            }
        } finally {
            // Delete only the directory created by this suite.
            try (var paths = Files.walk(temp)) {
                for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(path);
            }
        }
        System.out.println("\n=== ITERATION 2 ACCEPTANCE SUMMARY ===");
        System.out.println("Passed: " + (tests.size() - failed.size()) + "/" + tests.size());
        System.out.println("Failed: " + failed.size());
        failed.forEach(s -> System.out.println("FAIL: " + s));
        if (!failed.isEmpty()) throw new AssertionError("Some acceptance checks failed or are missing.");
        System.out.println("ALL AUTOMATED ITERATION 2 ACCEPTANCE CHECKS PASSED");
        System.out.println("Manual gameplay and final JAR verification remain separate.");
    }
    private static Path locateBank(String[] args) throws Exception {
        if (args.length == 1) {
            Path p = Path.of(args[0]).toAbsolutePath().normalize();
            if (Files.isRegularFile(p)) return p;
            throw new IllegalArgumentException("Question bank not found: " + p);
        }
        for (Path p : List.of(Path.of(BANK), Path.of("..", BANK))) {
            if (Files.isRegularFile(p)) return p.toAbsolutePath().normalize();
        }
        throw new IllegalStateException("Cannot find " + BANK + ". Supply its full path as a program argument.");
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
        assertions++;
    }
    private static List<Player> players() {
        return List.of(new Player("Alice", "Red"), new Player("Bob", "Green"),
                new Player("Charlie", "Yellow"), new Player("Dana", "Blue"));
    }
    // Fixed paths make special-square and capture scenarios deterministic.
    private static final class Fixture {
        final List<Player> players = players();
        final GameBoard board;
        final GameState state;
        final PieceMovement movement = new PieceMovement();
        final BoardPathId path;
        final String difficulty;
        Fixture(String difficulty, BoardPathId path, Map<Integer, SquareType> special) {
            this.path = path;
            this.difficulty = difficulty;
            GameConfiguration config = new GameConfiguration(players, difficulty);
            board = new GameBoard(config) {{
                List<Square> inner = createRegularPath(BoardPathId.PATH_52);
                List<Square> outer = difficulty.equals("Medium") ? createRegularPath(BoardPathId.PATH_64) : null;
                List<Square> active = path == BoardPathId.PATH_64 ? outer : inner;
                for (var entry : special.entrySet()) {
                    int index = entry.getKey();
                    SquareType type = entry.getValue();
                    active.set(index, new Square(index, type, type == SquareType.START ? "Red" : null));
                }
                registerPath(BoardPathId.PATH_52, inner);
                if (outer != null) registerPath(BoardPathId.PATH_64, outer);
            }};
            state = new GameState(config, board.getCastles());
        }
        Piece piece(int player, int number) { return board.getCastles().get(player).getPieces().get(number); }
        void place(Piece piece, int index) { state.setBoardPathPosition(piece, path, index); }
        void roll(int steps) {
            if (difficulty.equals("Easy")) state.setPendingDiceResult(steps);
            else state.setPendingDiceResults(steps, 2);
        }
        boolean at(Piece piece, int index) {
            var pos = state.getPiecePosition(piece);
            return pos.getZone() == PieceZone.BOARD_PATH && pos.getPath() == path && pos.getIndex() == index;
        }
        boolean move(Piece piece) { return movement.movePiece(piece, players.get(0), board, state); }
    }
    // US06 / FR2.5-2.9; ANSWERS Sheet1 rows 42,55,81,71,88,85.
    private static void captureAndBlock() {
        for (BoardPathId path : List.of(BoardPathId.PATH_52, BoardPathId.PATH_64)) {
            String difficulty = path == BoardPathId.PATH_52 ? "Easy" : "Medium";
            for (SquareType type : List.of(SquareType.REGULAR, SquareType.START, SquareType.SAFE,
                    SquareType.SURPRISE, SquareType.QUESTION_EASY)) {
                Fixture f = new Fixture(difficulty, path, Map.of(10, type));
                Piece own = f.piece(0,0), enemy = f.piece(1,0);
                f.place(own, 9); f.place(enemy, 10); f.roll(1);
                check(f.move(own) && f.at(own,10), "Landing failed: " + type);
                check(type.isProtected() ? f.at(enemy,10) : f.state.isInCastle(enemy), "Capture/protection: " + type);
                f.place(own,11); f.place(enemy,10);
                var outcome = f.movement.movePieceBackwardWithOutcome(own, 1, f.board, f.state);
                check(outcome.isMoved() && f.at(own,10), "Backward landing: " + type);
                check(type.isProtected() ? f.at(enemy,10) : f.state.isInCastle(enemy), "Backward capture/protection: " + type);
            }
            Fixture f = new Fixture(difficulty, path, Map.of());
            Piece own = f.piece(0,0), alternative = f.piece(0,1);
            f.place(own,5); f.place(alternative,20);
            f.place(f.piece(1,0),8); f.place(f.piece(1,1),8); f.roll(4);
            check(!f.movement.canMove(own,f.players.get(0),f.board,f.state), "Full move must take priority");
            check(f.movement.canMove(alternative,f.players.get(0),f.board,f.state), "Full alternative rejected");
            f.state.returnToCastle(alternative);
            check(f.move(own) && f.at(own,7), "Partial move should stop before block");
            check(f.at(f.piece(1,0),8) && f.at(f.piece(1,1),8), "Block changed");
        }
    }
    // US07 / FR2.10,9.1-9.5; ANSWERS 12,53,78,104.
    private static void homeAndFinish() {
        for (String difficulty : List.of("Easy","Medium")) {
            GameConfiguration config = new GameConfiguration(players(), difficulty);
            GameBoard board = BoardCreator.forDifficulty(difficulty).createBoard(config);
            GameState state = new GameState(config,board.getCastles());
            PieceMovement movement = new PieceMovement();
            for (int i = 0; i < 4; i++) {
                Player owner = config.getPlayers().get(i);
                Piece p = board.getCastles().get(i).getPieces().get(0);
                state.setHomePathPosition(p,4);
                if (difficulty.equals("Easy")) state.setPendingDiceResult(2);
                else state.setPendingDiceResults(2,3);
                check(!movement.canMove(p,owner,board,state), "Overshoot accepted");
                if (difficulty.equals("Easy")) state.setPendingDiceResult(1);
                else state.setPendingDiceResults(1,1);
                check(movement.movePiece(p,owner,board,state), "Exact finish rejected");
                check(state.getPiecePosition(p).getZone() == PieceZone.FINISHED, "Wrong finished position");
                check(!movement.canMove(p,owner,board,state), "Finished piece can move");
                check(!owner.hasFinishedGame(), "One piece must not finish a player");
                for (Piece other : board.getCastles().get(i).getPieces().subList(1,4)) {
                    check(movement.movePieceDirectToFinish(other,state), "Direct-finish exception failed");
                }
                check(owner.hasFinishedGame(), "Four finished pieces did not finish player");
                check(state.getFinishedRanking().get(i).equals(owner), "Ranking order incorrect");
            }
        }
    }
    // US08 / FR8.1-8.11; ANSWERS 82 and 98.
    private static void boostAndZero() {
        PieceMovement movement = new PieceMovement();
        for (int steps=1;steps<=6;steps++) {
            for (int boost=1;boost<=3;boost++) {
                check(movement.calculateMediumSteps(steps,boost)==steps*(boost-1), "Wrong Boost product");
            }
            for (int boost=1;boost<=6;boost++) {
                check(movement.calculateUltraBoostSteps(steps,boost)==steps*(boost-1), "Wrong UltraBoost product");
            }
        }
        for (SquareType type : List.of(SquareType.QUESTION_EASY,SquareType.QUESTION_MEDIUM,
                SquareType.QUESTION_HARD,SquareType.SURPRISE)) {
            for (boolean ultra : List.of(false,true)) {
                Fixture f = new Fixture("Medium",BoardPathId.PATH_64,Map.of(10,type));
                Piece p=f.piece(0,0); f.place(p,10);
                if (ultra) f.state.setPendingUltraBoostResults(3,1);
                else f.state.setPendingDiceResults(3,1);
                check(!f.movement.canMove(p,f.players.get(0),f.board,f.state), "Zero multiplier legal on "+type);
                var outcome = f.movement.movePieceWithOutcome(p,f.players.get(0),f.board,f.state);
                check(!outcome.isMoved() && outcome.getLandedSquare()==null && f.at(p,10), "Zero multiplier reactivates square");
            }
        }
    }
    // US09 / FR4.1-4.9,5.6: validate the actual final bank, not a fixed 30-row fixture.
    private static void questionBank() throws Exception {
        QuestionRepository repository = new ExcelQuestionAdapter(Files.newInputStream(Path.of(BANK)));
        QuestionService service = new QuestionService(repository);
        Set<String> ids = new HashSet<>(), texts = new HashSet<>();
        int total=0;
        for (String difficulty : List.of("Easy","Medium","Hard")) {
            List<Question> questions = repository.getQuestionsByDifficulty(difficulty);
            check(!questions.isEmpty(), "Missing difficulty: " + difficulty);
            int steps = switch(difficulty) { case "Easy" -> 1; case "Medium" -> 2; default -> 3; };
            for (Question q : questions) {
                check(q.getQuestionId()!=null && !q.getQuestionId().isBlank() && ids.add(q.getQuestionId().trim()), "Duplicate/missing ID");
                check(q.getQuestionText()!=null && !q.getQuestionText().isBlank() && texts.add(q.getQuestionText().trim().toLowerCase(Locale.ROOT)), "Duplicate/missing question");
                check(q.getDifficulty().equalsIgnoreCase(difficulty), "Incorrect difficulty");
                check(q.getOptions().size()==4 && q.getOptions().stream().noneMatch(String::isBlank), "Invalid options");
                check(q.getOptions().stream().map(String::trim).map(s->s.toLowerCase(Locale.ROOT)).distinct().count()==4, "Duplicate options");
                check(q.getCorrectAnswerIndex()>=0 && q.getCorrectAnswerIndex()<4, "Invalid answer index");
                check(!q.getExplanation().isBlank() && !q.getTopic().isBlank() && !q.getSource().isBlank(), "Missing explanation/topic/source");
                for(int i=0;i<4;i++) {
                    check(q.isCorrectAnswer(i)==(i==q.getCorrectAnswerIndex()), "Incorrect answer evaluation");
                    check(service.calculateMovementSteps(q,i)==(i==q.getCorrectAnswerIndex()?steps:-steps), "Incorrect answer movement");
                }
                total++;
            }
            for(int i=0;i<20;i++) check(questions.contains(service.getRandomQuestion(difficulty)), "Random question from wrong difficulty");
            System.out.println(difficulty + ": " + questions.size());
        }
        check(total>=30,"Expected at least 30 questions, got " + total);
    }
    // Six real dialog cases, including feedback timing and locked answer selection.
    private static void questionUI() throws Exception {
        for (String difficulty : List.of("Easy","Medium","Hard")) {
            for (boolean correct : List.of(true,false)) {
                Question q = new Question("Q_TEST","Test question",List.of("A","B","C","D"),0,
                        "Test explanation",difficulty,"Test topic","Test source");
                QuestionController controller = new QuestionController(new QuestionService(d->List.of(q)));
                int chosen = correct ? 0 : 1;
                long[] clicked = {0};
                Throwable[] error = {null};
                boolean[] locked = {false};
                javax.swing.Timer auto = new javax.swing.Timer(100,event->{
                    for (Window w : Window.getWindows()) {
                        if (w instanceof QuestionDialog dialog && dialog.isShowing()) {
                            try {
                                if(clicked[0]!=0) return;
                                check(dialog.getSelectedAnswerIndex()==-1,"Answer chosen before input");
                                Object panel = field(dialog,"questionPanel");
                                JButton[] buttons = (JButton[]) field(panel,"answerButtons");
                                check(buttons.length==4,"Expected four answer buttons");
                                clicked[0]=System.nanoTime();
                                buttons[chosen].doClick(0);
                                check(dialog.getSelectedAnswerIndex()==chosen,"Wrong selected answer");
                                check(Arrays.stream(buttons).noneMatch(JButton::isEnabled),"Answer buttons remain enabled");
                                buttons[(chosen+1)%4].doClick(0);
                                locked[0]=dialog.getSelectedAnswerIndex()==chosen;
                            } catch(Throwable failure) { error[0]=failure; dialog.dispose(); }
                            break;
                        }
                    }
                });
                auto.start();
                try {
                    int movement=controller.askQuestion(null,difficulty,"Acceptance player");
                    if(error[0]!=null) throw new AssertionError("Dialog test failed",error[0]);
                    int steps=difficulty.equals("Easy")?1:difficulty.equals("Medium")?2:3;
                    check(clicked[0]!=0 && locked[0],"Single selection was not preserved");
                    check(System.nanoTime()-clicked[0]>=TimeUnit.MILLISECONDS.toNanos(4800),"Feedback closed too early");
                    check(movement==(correct?steps:-steps),"Incorrect controller movement");
                } finally { auto.stop(); }
            }
        }
    }
    private static Object field(Object instance,String name) throws Exception {
        Field field=instance.getClass().getDeclaredField(name); field.setAccessible(true); return field.get(instance);
    }
    // US11: CSV schema, append preservation and invalid-header failure.
    private static void history() throws Exception {
        Path csv=Path.of("isolated-acceptance-history.csv");
        GameResultCsvWriter writer=new GameResultCsvWriter(csv);
        LocalDateTime time=LocalDateTime.of(2026,12,5,12,30);
        check(writer.getNextGameId()==1,"New history ID must be 1");
        writer.append(new GameResult(1,"Easy",time,List.of("Alice","Bob"),65));
        List<String> first=Files.readAllLines(csv);
        check(first.size()==2 && first.get(0).equals(HEADER),"Official CSV header/row count");
        check(first.get(1).endsWith("00:01:05"),"Wrong duration");
        writer=new GameResultCsvWriter(csv);
        check(writer.getNextGameId()==2,"ID not persisted");
        writer.append(new GameResult(2,"Medium",time,List.of("Charlie","Dana","Alice","Bob"),3661));
        List<String> second=Files.readAllLines(csv);
        check(second.size()==3 && second.subList(0,2).equals(first),"Previous result changed");
        check(second.get(2).endsWith("01:01:01"),"Wrong second duration");
        Path invalid=Path.of("invalid-acceptance-history.csv");
        Files.writeString(invalid,"invalid_header\n");
        try {
            new GameResultCsvWriter(invalid).append(new GameResult(1,"Easy",time,List.of("A","B"),1));
            throw new AssertionError("Invalid history accepted");
        } catch (java.io.IOException expected) {
            check(Files.readString(invalid).equals("invalid_header\n"),"Invalid history overwritten");
        }
    }
    // Structural checks complement the dedicated functional pattern tests.
    private static void patterns() throws Exception {
        check(QuestionRepository.class.isAssignableFrom(ExcelQuestionAdapter.class),"Adapter does not implement target");
        check(QuestionService.class.getConstructor(QuestionRepository.class)!=null,"Service does not accept abstraction");
        check(BoardCreator.forDifficulty("Easy") instanceof EasyBoardCreator,"Wrong Easy creator");
        check(BoardCreator.forDifficulty("Medium") instanceof MediumBoardCreator,"Wrong Medium creator");
        try { BoardCreator.forDifficulty("Hard"); throw new AssertionError("Unsupported creator accepted"); }
        catch (IllegalArgumentException expected) { assertions++; }
        try { BoardCreator.forDifficulty("Easy").createBoard(new GameConfiguration(players(),"Medium"));
            throw new AssertionError("Mismatched configuration accepted"); }
        catch (IllegalArgumentException expected) { assertions++; }
        for (Class<?> observer : List.of(BoardPanel.class,DicePanel.class,GameSidebarPanel.class)) {
            check(GameObserver.class.isAssignableFrom(observer),"Missing observer: " + observer.getName());
        }
        for (Class<?> subject : List.of(GameState.class,TurnManager.class)) {
            check(Arrays.stream(subject.getDeclaredFields()).anyMatch(f->f.getType()==ObserverSupport.class),"Missing ObserverSupport composition");
        }
        SurpriseManager manager=new SurpriseManager(()->0.05);
        check(manager.getRegisteredStrategies().size()==6,"Expected six default strategies");
        double[] odds={0.10,0.10,0.10,0.30,0.30,0.10};
        for(int i=0;i<odds.length;i++) {
            var entry=manager.getRegisteredStrategies().get(i);
            check(Math.abs(entry.getProbability()-odds[i])<1e-9,"Wrong Surprise probability");
            check(entry.getStrategy() instanceof SurpriseStrategy,"Missing strategy contract");
        }
    }
}
