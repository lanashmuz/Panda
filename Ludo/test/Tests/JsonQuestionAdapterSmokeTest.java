package Tests;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;

import Model.ExcelQuestionAdapter;
import Model.JsonQuestionAdapter;
import Model.Question;

public class JsonQuestionAdapterSmokeTest {

    public static void main(String[] args) throws Exception {

        // Load the original questions from the external Excel file.
        InputStream input = Files.newInputStream(
                Path.of("..", "question_Panda.xlsx"));

        ExcelQuestionAdapter excelAdapter =
                new ExcelQuestionAdapter(input);

        List<Question> originalQuestions = new ArrayList<>();

        originalQuestions.addAll(
                excelAdapter.getQuestionsByDifficulty("Easy"));

        originalQuestions.addAll(
                excelAdapter.getQuestionsByDifficulty("Medium"));

        originalQuestions.addAll(
                excelAdapter.getQuestionsByDifficulty("Hard"));

        // Convert the existing questions to JSON.
        String json = JsonQuestionAdapter.toJson(originalQuestions);

        // Load questions from the JSON representation.
        JsonQuestionAdapter jsonAdapter =
                new JsonQuestionAdapter(json);

        // Verify that all 40 questions were preserved.
        if (originalQuestions.size() != 40
                || jsonAdapter.getAllQuestions().size() != 40) {

            throw new AssertionError("Incorrect question count.");
        }

        // Verify that all question fields were preserved.
        String restoredJson = JsonQuestionAdapter.toJson(
                jsonAdapter.getAllQuestions());

        if (!json.equals(restoredJson)) {
            throw new AssertionError("Question data was changed.");
        }

        // Verify question filtering by difficulty.
        for (String difficulty : List.of("Easy", "Medium", "Hard")) {

            int count = jsonAdapter
                    .getQuestionsByDifficulty(difficulty).size();

            int expectedCount = difficulty.equals("Medium") ? 14 : 13;

            if (count != expectedCount) {
                throw new AssertionError(
                        "Incorrect question count for " + difficulty);
            }

            System.out.println("PASS: " + difficulty + " - " + count);
        }

        System.out.println("PASS: All 40 questions preserved.");
        System.out.println("PASS: JSON conversion successful.");
    }
}