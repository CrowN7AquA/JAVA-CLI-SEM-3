package com.nowline;

import java.util.*;

public class QuizQuestion {
    private final String question, correct, source;
    private final List<String> options;

    public QuizQuestion(String question, String correct, List<String> wrong, String source)
            throws InvalidQuizQuestionException {
        List<String> choices = new ArrayList<>(wrong);
        choices.add(correct);
        Set<String> unique = new HashSet<>();
        for (String choice : choices) unique.add(choice.trim().toLowerCase(Locale.ROOT));
        if (question.isBlank() || choices.size() != 4 || unique.size() != 4 || unique.contains(""))
            throw new InvalidQuizQuestionException("Question requires four distinct answers.");
        this.question = question;
        this.correct = correct;
        this.source = source;
        Collections.shuffle(choices);
        this.options = List.copyOf(choices);
    }
    public String getQuestion() { return question; }
    public String getCorrect() { return correct; }
    public String getSource() { return source; }
    public String getOption(int index) { return options.get(index); }
    public boolean isCorrect(int index) { return index >= 0 && index < 4 && correct.equals(options.get(index)); }
}
