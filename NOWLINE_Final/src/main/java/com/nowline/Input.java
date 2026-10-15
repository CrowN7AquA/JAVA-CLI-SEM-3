package com.nowline;
import java.util.Scanner;
import java.io.Console;
import java.util.Arrays;
final class Input {
    private Input() { }
    static String ask(Scanner sc, String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }
    static String password(Scanner sc, String prompt) {
        Console console = System.console();
        if (console != null) {
            char[] chars = console.readPassword("%s", prompt);
            if (chars == null) throw new java.util.NoSuchElementException("Input ended");
            String result = new String(chars); Arrays.fill(chars, '\0'); return result;
        }
        System.out.print(prompt + " (visible in this terminal) ");
        return sc.nextLine();
    }
}
