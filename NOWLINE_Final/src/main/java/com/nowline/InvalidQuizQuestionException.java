package com.nowline;

public class InvalidQuizQuestionException extends Exception {
    private static final long serialVersionUID = 1L;

    public InvalidQuizQuestionException(String message) {
        super(message);
    }
}
