package ModelTests;

import static org.junit.Assert.*;

import java.util.List;

import org.junit.Before;
import org.junit.Test;

import Model.Question;
import Model.QuestionValidator;

public class QuestionValidatorTest {

    private String questionId;
    private String questionText;
    private List<String> options;
    private int correctAnswerIndex;
    private String difficulty;

    // Prepare valid question data before each test.
    @Before
    public void setUp() {
        questionId = "Q001";
        questionText = "What does UML stand for?";
        options = List.of(
                "Unified Modeling Language",
                "Universal Machine Logic",
                "User Management Layer",
                "Unified Model Library");
        correctAnswerIndex = 0;
        difficulty = "Easy";
    }

    // QV-UT-01: Validate a valid Question object.
    @Test
    public void testValidQuestion() {
        Question question = new Question(
                questionId,
                questionText,
                options,
                correctAnswerIndex,
                "Sample explanation",
                difficulty,
                "Modeling",
                "Course material");

        QuestionValidator.validate(question);
    }

    // QV-UT-02: Reject a null Question object.
    @Test
    public void testNullQuestion() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validate(null));
    }

    // QV-UT-03: Reject an empty question ID.
    @Test
    public void testEmptyQuestionId() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        "", questionText, options,
                        correctAnswerIndex, difficulty));
    }

    // QV-UT-04: Reject blank question text.
    @Test
    public void testBlankQuestionText() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, " ", options,
                        correctAnswerIndex, difficulty));
    }

    // QV-UT-05: Reject a missing options list.
    @Test
    public void testNullOptions() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, questionText, null,
                        correctAnswerIndex, difficulty));
    }

    // QV-UT-06: Reject fewer than four options.
    @Test
    public void testTooFewOptions() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, questionText,
                        List.of("A", "B", "C"),
                        correctAnswerIndex, difficulty));
    }

    // QV-UT-07: Reject more than four options.
    @Test
    public void testTooManyOptions() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, questionText,
                        List.of("A", "B", "C", "D", "E"),
                        correctAnswerIndex, difficulty));
    }

    // QV-UT-08: Reject a blank answer option.
    @Test
    public void testBlankOption() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, questionText,
                        List.of("A", " ", "C", "D"),
                        correctAnswerIndex, difficulty));
    }

    // QV-UT-09: Reject an index below the valid range.
    @Test
    public void testNegativeAnswerIndex() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, questionText, options,
                        -1, difficulty));
    }

    // QV-UT-10: Accept the lower valid boundary.
    @Test
    public void testMinimumAnswerIndex() {
        QuestionValidator.validateFields(
                questionId, questionText, options,
                0, difficulty);
    }

    // QV-UT-11: Accept the upper valid boundary.
    @Test
    public void testMaximumAnswerIndex() {
        QuestionValidator.validateFields(
                questionId, questionText, options,
                3, difficulty);
    }

    // QV-UT-12: Reject an index above the valid range.
    @Test
    public void testAnswerIndexTooHigh() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, questionText, options,
                        4, difficulty));
    }

    // QV-UT-13: Reject an unsupported difficulty.
    @Test
    public void testInvalidDifficulty() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, questionText, options,
                        correctAnswerIndex, "Extreme"));
    }

    // QV-UT-14: Reject a missing difficulty.
    @Test
    public void testNullDifficulty() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, questionText, options,
                        correctAnswerIndex, null));
    }

    // QV-UT-15: Accept all supported difficulty levels.
    @Test
    public void testValidDifficultyLevels() {
        for (String level : List.of("Easy", "Medium", "Hard")) {
            QuestionValidator.validateFields(
                    questionId, questionText, options,
                    correctAnswerIndex, level);
        }
    }
    
 // QV-UT-16: Reject identical answer options.
    @Test
    public void testDuplicateOptions() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, questionText,
                        List.of("A", "A", "C", "D"),
                        correctAnswerIndex, difficulty));
    }

    // QV-UT-17: Reject duplicates with different casing
    // or surrounding spaces.
    @Test
    public void testNormalizedDuplicateOptions() {
        assertThrows(IllegalArgumentException.class,
                () -> QuestionValidator.validateFields(
                        questionId, questionText,
                        List.of("Adapter", " adapter ",
                                "Singleton", "Observer"),
                        correctAnswerIndex, difficulty));
    }
}