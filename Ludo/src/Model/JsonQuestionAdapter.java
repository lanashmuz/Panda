
package Model;

import java.util.ArrayList;
import java.util.List;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

// Adapts JSON question data to the QuestionRepository interface.
public class JsonQuestionAdapter implements QuestionRepository {

    private static final Gson gson = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    private final List<Question> questions;

    // Converts JSON data into validated Question objects.
    public JsonQuestionAdapter(String json) {

        QuestionData[] data = gson.fromJson(json, QuestionData[].class);

        if (data == null) {
            throw new IllegalArgumentException("Invalid JSON question bank.");
        }

        List<Question> loadedQuestions = new ArrayList<>();

        for (QuestionData item : data) {
            if (item == null || item.correctAnswerIndex() == null) {
                throw new IllegalArgumentException("Invalid question data.");
            }

            loadedQuestions.add(new Question(
                    item.questionId(),
                    item.questionText(),
                    item.options(),
                    item.correctAnswerIndex(),
                    item.explanation(),
                    item.difficulty(),
                    item.topic(),
                    item.source()
            ));
        }

        this.questions = List.copyOf(loadedQuestions);
    }

    // Converts a list of questions into JSON format.
    public static String toJson(List<Question> questions) {
        return gson.toJson(questions);
    }

    // Returns all questions in the repository.
    public List<Question> getAllQuestions() {
        return List.copyOf(questions);
    }

    // Returns questions matching the requested difficulty.
    @Override
    public List<Question> getQuestionsByDifficulty(String difficulty) {

        if (difficulty == null) {
            return List.of();
        }

        return questions.stream()
                .filter(q -> difficulty.trim()
                        .equalsIgnoreCase(q.getDifficulty()))
                .toList();
    }

    // Represents the fields stored in the JSON question bank.
    private record QuestionData(
            String questionId,
            String questionText,
            List<String> options,
            Integer correctAnswerIndex,
            String explanation,
            String difficulty,
            String topic,
            String source
    ) {}
}
