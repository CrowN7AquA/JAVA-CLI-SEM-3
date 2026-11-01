package com.nowline;

import java.io.*;
import java.sql.*;
import java.util.*;
import java.util.stream.Collectors;

public class QuizService {
    private final QuizApi api = new QuizApi();
    private final NewsService news = new NewsService();

    public void start(int userId, Scanner sc) {
        System.out.println("\n========== QUIZ ==========");
        System.out.println("1. News reading quiz (NewsAPI)\n2. General knowledge\n3. Politics\n4. Sports\n5. Science & nature\n6. Geography\n0. Back");
        String choice = Input.ask(sc, "Enter choice: ");
        String category = switch (choice) {
            case "1" -> "news-reading"; case "2" -> "general"; case "3" -> "politics";
            case "4" -> "sports"; case "5" -> "science"; case "6" -> "geography"; default -> "";
        };
        if (category.isEmpty()) { if (!choice.equals("0")) System.out.println("Invalid choice."); return; }
        try {
            if (!new UserRepository().canQuiz(userId)) { System.out.println("Quiz access is disabled for this account."); return; }
            System.out.println("Loading questions...");
            List<QuizQuestion> questions;
            if (category.equals("news-reading")) {
                List<Article> articles = news.fetchLive("top");
                questions = QuizApi.fromNews(articles);
                if (!questions.isEmpty()) System.out.println("Match each real news summary to its headline.");
            } else questions = api.fetch(category);
            if (questions.isEmpty()) { System.out.println("No valid questions available. Try another category or retry later."); return; }
            List<Integer> answers = new ArrayList<>();
            for (int i = 0; i < questions.size(); i++) {
                QuizQuestion q = questions.get(i);
                System.out.printf("%nQuestion %d/%d: %s%n", i+1, questions.size(), q.getQuestion());
                for (int j = 0; j < 4; j++) System.out.println((char)('A'+j) + ". " + q.getOption(j));
                String selected;
                do { selected = Input.ask(sc, "Answer (A/B/C/D, S=skip, 0=cancel attempt): ").toUpperCase(Locale.ROOT);
                    if (!selected.matches("[ABCDS0]")) System.out.println("Invalid answer."); }
                while (!selected.matches("[ABCDS0]"));
                if (selected.equals("0")) { System.out.println("Attempt cancelled; nothing saved."); return; }
                int index = selected.equals("S") ? -1 : selected.charAt(0)-'A';
                answers.add(index);
                System.out.println(q.isCorrect(index) ? "Correct!" : "Correct answer: " + q.getCorrect());
                System.out.println("Source: " + q.getSource());
            }
            int score = score(questions, answers);
            System.out.printf("%nScore: %d/%d (%.1f%%)%n", score, questions.size(), score*100.0/questions.size());
            saveAttempt(userId, category, score, questions, answers);
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); System.out.println("Quiz interrupted."); }
        catch (NoSuchElementException e) { throw e; }
        catch (Exception e) { System.out.println("Quiz could not complete: " + e.getMessage()); }
    }

    static int score(List<QuizQuestion> questions, List<Integer> answers) {
        int score = 0;
        for (int i = 0; i < questions.size(); i++) if (questions.get(i).isCorrect(answers.get(i))) score++;
        return score;
    }

    private void saveAttempt(int userId, String category, int score, List<QuizQuestion> questions, List<Integer> answers) throws SQLException {
        try (Connection c = DB.open()) {
            c.setAutoCommit(false);
            try {
                if (!new UserRepository().canQuiz(c, userId)) throw new SQLException("Quiz access is disabled.");
                int attemptId;
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO quiz_attempts(user_id,category,score,total_questions) VALUES(?,?,?,?)", Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1,userId); ps.setString(2,category); ps.setInt(3,score); ps.setInt(4,questions.size()); ps.executeUpdate();
                    try (ResultSet rs = ps.getGeneratedKeys()) { if (!rs.next()) throw new SQLException("Missing attempt ID"); attemptId = rs.getInt(1); }
                }
                try (PreparedStatement ps = c.prepareStatement("INSERT INTO quiz_attempt_answers(attempt_id,question_text,selected_text,correct_text,source_ref,is_correct) VALUES(?,?,?,?,?,?)")) {
                    for (int i=0; i<questions.size(); i++) {
                        QuizQuestion q=questions.get(i); int a=answers.get(i);
                        ps.setInt(1,attemptId); ps.setString(2,q.getQuestion()); ps.setString(3,a<0?"Skipped":q.getOption(a));
                        ps.setString(4,q.getCorrect()); ps.setString(5,q.getSource()); ps.setBoolean(6,q.isCorrect(a)); ps.addBatch();
                    }
                    ps.executeBatch();
                }
                c.commit();
                System.out.println("Quiz attempt saved. ID: " + attemptId);
            } catch (SQLException e) { c.rollback(); throw e; }
        }
    }

    public void history(int userId, Scanner sc) {
        List<QuizAttempt> attempts = loadAttempts(userId);
        System.out.println("\n========== QUIZ HISTORY ==========");
        if (attempts.isEmpty()) {
            System.out.println("No quiz attempts found.");
            return;
        }

        List<QuizAttempt> recent = attempts.stream()
                .sorted(Comparator.comparing(QuizAttempt::getAttemptedAt).reversed())
                .limit(10)
                .collect(Collectors.toList());

        StringBuilder report = new StringBuilder();
        for (QuizAttempt attempt : recent) {
            report.append("Attempt ").append(attempt.getId())
                    .append(" | ").append(attempt.getCategory())
                    .append(" | ").append(attempt.getScore()).append("/").append(attempt.getTotalQuestions())
                    .append(" | ").append(String.format("%.2f%%", attempt.getPercentage()))
                    .append(" | ").append(attempt.getAttemptedAt()).append('\n');
        }
        System.out.print(report);

        double average = attempts.stream().mapToDouble(QuizAttempt::getPercentage).average().orElse(0.0);
        Map<String, Long> categoryCounts = attempts.stream()
                .collect(Collectors.groupingBy(QuizAttempt::getCategory, TreeMap::new, Collectors.counting()));
        System.out.printf("\nTotal attempts: %d | Average percentage: %.2f%%%n", attempts.size(), average);
        System.out.println("Attempts by category:");
        categoryCounts.forEach((key, value) -> System.out.println(key + ": " + value));

        System.out.print("Enter an attempt ID to view answers, E to export CSV, or 0 to return: ");
        String choice = sc.nextLine().trim();
        if (choice.equalsIgnoreCase("E")) exportHistory(attempts, userId);
        else if (!choice.equals("0")) {
            try { showAttemptDetails(Integer.parseInt(choice), userId); }
            catch (NumberFormatException e) { System.out.println("Invalid attempt ID."); }
        }
    }

    List<QuizAttempt> loadAttempts(int userId) {
        List<QuizAttempt> attempts = new ArrayList<>();
        String sql = "SELECT attempt_id,category,score,total_questions,attempted_at " +
                     "FROM quiz_attempts WHERE user_id=? ORDER BY attempted_at DESC";
        try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) attempts.add(mapAttempt(rs));
            }
        } catch (SQLException e) {
            System.out.println("Could not load quiz history: " + e.getMessage());
        }
        return attempts;
    }

    private QuizAttempt mapAttempt(ResultSet rs) throws SQLException {
        return new QuizAttempt(rs.getInt("attempt_id"), rs.getString("category"),
                rs.getInt("score"), rs.getInt("total_questions"), rs.getString("attempted_at"));
    }

    private void showAttemptDetails(int attemptId, int userId) {
        String sql = "SELECT aa.question_text,aa.selected_text,aa.correct_text,aa.source_ref,aa.is_correct " +
                "FROM quiz_attempt_answers aa JOIN quiz_attempts qa ON aa.attempt_id=qa.attempt_id " +
                "WHERE aa.attempt_id=? AND qa.user_id=? ORDER BY aa.answer_id";
        try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, attemptId);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                boolean found = false;
                while (rs.next()) {
                    found = true;
                    System.out.println("\nQuestion: " + rs.getString("question_text"));
                    System.out.println("Your answer: " + rs.getString("selected_text"));
                    System.out.println("Correct answer: " + rs.getString("correct_text"));
                    System.out.println(rs.getBoolean("is_correct") ? "Result: Correct" : "Result: Incorrect/Skipped");
                    System.out.println("Source: " + rs.getString("source_ref"));
                }
                if (!found) System.out.println("No answer details found. This may be an attempt saved by the older NOWLINE version.");
            }
        } catch (SQLException e) {
            System.out.println("Could not load attempt details: " + e.getMessage());
        }
    }

    private void exportHistory(List<QuizAttempt> attempts, int userId) {
        File folder = new File("exports");
        if (!folder.exists() && !folder.mkdirs()) {
            System.out.println("Could not create exports folder.");
            return;
        }
        String path = "exports/quiz_history_user_" + userId + ".csv";
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(path, java.nio.charset.StandardCharsets.UTF_8))) {
            writer.write("attempt_id,category,score,total_questions,percentage,attempted_at");
            writer.newLine();
            for (QuizAttempt attempt : attempts) {
                writer.write(attempt.getId() + "," + attempt.getCategory() + "," + attempt.getScore() + "," +
                        attempt.getTotalQuestions() + "," + String.format(java.util.Locale.ROOT, "%.2f", attempt.getPercentage()) + "," +
                        '"' + attempt.getAttemptedAt().replace("\"", "\"\"") + '"');
                writer.newLine();
            }
            System.out.println("Quiz history exported to: " + path);
        } catch (IOException e) {
            System.out.println("Could not export quiz history: " + e.getMessage());
        }
    }
}
