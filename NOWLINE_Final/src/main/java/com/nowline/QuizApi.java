package com.nowline;

import java.net.URI;
import java.net.http.*;
import java.time.Duration;
import java.nio.charset.StandardCharsets;
import java.util.*;
import com.google.gson.*;

// Open Trivia DB supplies actual MCQs; it does not guarantee recent current affairs.
public class QuizApi {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();
    public List<QuizQuestion> fetch(String category) throws Exception {
        int id = switch (category) {
            case "general" -> 9; case "politics" -> 24; case "sports" -> 21;
            case "science" -> 17; case "geography" -> 22; default -> throw new IllegalArgumentException("Unknown quiz category");
        };
        String url = "https://opentdb.com/api.php?amount=5&type=multiple&encode=base64&category=" + id;
        HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(15)).GET().build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() != 200) throw new IllegalStateException("Trivia API HTTP " + response.statusCode());
        return parse(response.body());
    }
    static List<QuizQuestion> parse(String body) {
        JsonObject data = JsonParser.parseString(body).getAsJsonObject();
        int code = data.get("response_code").getAsInt();
        if (code != 0) throw new IllegalStateException(code == 5 ? "Trivia API rate limit. Retry after a few seconds." : "Trivia API response code " + code);
        JsonArray rows = data.getAsJsonArray("results");
        List<QuizQuestion> result = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (int i = 0; i < rows.size(); i++) {
            try {
                JsonObject row = rows.get(i).getAsJsonObject();
                String question = decode(row.get("question").getAsString());
                String correct = decode(row.get("correct_answer").getAsString());
                JsonArray incorrect = row.getAsJsonArray("incorrect_answers");
                List<String> wrong = new ArrayList<>();
                for (int j = 0; j < incorrect.size(); j++) wrong.add(decode(incorrect.get(j).getAsString()));
                QuizQuestion q = new QuizQuestion(question, correct, wrong, "Open Trivia DB");
                if (seen.add(question)) result.add(q);
            } catch (InvalidQuizQuestionException | RuntimeException e) {
                System.out.println("Skipped invalid API question.");
            }
        }
        return result;
    }
    private static String decode(String s) { return new String(Base64.getDecoder().decode(s), StandardCharsets.UTF_8); }

    // Current-affairs reading quiz: match real API descriptions to real headlines.
    static List<QuizQuestion> fromNews(List<Article> articles) {
        List<String> titles = articles.stream().map(Article::getTitle).filter(t -> !t.isBlank()).distinct().toList();
        List<QuizQuestion> result = new ArrayList<>();
        Set<String> used = new HashSet<>();
        for (Article a : articles) {
            String summary = a.getDescription();
            if (summary == null || summary.isBlank() || summary.equals("No description available.") || !used.add(a.getTitle())) continue;
            List<String> wrong = new ArrayList<>(titles.stream().filter(t -> !t.equalsIgnoreCase(a.getTitle())).toList());
            if (wrong.size() < 3) continue;
            Collections.shuffle(wrong);
            try {
                result.add(new QuizQuestion("Which headline matches this news summary?\n" + summary,
                        a.getTitle(), wrong.subList(0, 3), a.getUrl()));
            } catch (InvalidQuizQuestionException ignored) { }
            if (result.size() == 5) break;
        }
        return result;
    }
}
