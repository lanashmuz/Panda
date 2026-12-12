package Model;

import java.util.List;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

public final class QuestionValidator {

    private QuestionValidator() {
    }

    // Validates an existing Question object.
    public static void validate(Question question) {

        if (question == null) {
            throw new IllegalArgumentException(
                    "Question cannot be null.");
        }

        validateFields(
                question.getQuestionId(),
                question.getQuestionText(),
                question.getOptions(),
                question.getCorrectAnswerIndex(),
                question.getDifficulty());
    }

    // Validates question data before creation or modification.
    public static void validateFields(
            String questionId,
            String questionText,
            List<String> options,
            int correctAnswerIndex,
            String difficulty) {

        if (questionId == null || questionId.isBlank()) {
            throw new IllegalArgumentException(
                    "Question ID cannot be empty.");
        }

        if (questionText == null || questionText.isBlank()) {
            throw new IllegalArgumentException(
                    "Question text cannot be empty.");
        }

        if (options == null || options.size() != 4) {
            throw new IllegalArgumentException(
                    "A question must have exactly four options.");
        }

     // Ensure all answer options are non-empty and unique.
        Set<String> uniqueOptions = new HashSet<>();

        for (String option : options) {
            if (option == null || option.isBlank()) {
                throw new IllegalArgumentException(
                        "Answer options cannot be empty.");
            }

            String normalizedOption =
                    option.strip().toLowerCase(Locale.ROOT);

            if (!uniqueOptions.add(normalizedOption)) {
                throw new IllegalArgumentException(
                        "Answer options must be unique.");
            }
        }

        if (correctAnswerIndex < 0 || correctAnswerIndex > 3) {
            throw new IllegalArgumentException(
                    "Correct answer index must be between 0 and 3.");
        }

        if (difficulty == null
                || !(difficulty.trim().equalsIgnoreCase("Easy")
                || difficulty.trim().equalsIgnoreCase("Medium")
                || difficulty.trim().equalsIgnoreCase("Hard"))) {

            throw new IllegalArgumentException(
                    "Invalid question difficulty.");
        }
    }
}