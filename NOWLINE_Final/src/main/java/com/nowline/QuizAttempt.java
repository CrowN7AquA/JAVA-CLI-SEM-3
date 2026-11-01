package com.nowline;

public class QuizAttempt {
    private final int id;
    private final String category;
    private final int score;
    private final int totalQuestions;
    private final String attemptedAt;

    public QuizAttempt(int id, String category, int score, int totalQuestions, String attemptedAt) {
        this.id = id;
        this.category = category;
        this.score = score;
        this.totalQuestions = totalQuestions;
        this.attemptedAt = attemptedAt;
    }

    public int getId() { return id; }
    public String getCategory() { return category; }
    public int getScore() { return score; }
    public int getTotalQuestions() { return totalQuestions; }
    public String getAttemptedAt() { return attemptedAt; }

    public double getPercentage() {
        if (totalQuestions == 0) return 0;
        return score * 100.0 / totalQuestions;
    }
}
