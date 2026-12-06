package com.nowline;

import java.util.*;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import com.google.gson.*;

// Standalone test runner; no JUnit or MySQL required for these tests.
public class SelfTest {
    private static int passed;
    private static void check(boolean condition,String name) {
        if(!condition) throw new AssertionError(name);
        System.out.println("PASS: " + name); passed++;
    }
    private static String base64(String s) { return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8)); }
    public static void main(String[] args) throws Exception {
        QuizQuestion q = new QuizQuestion("Capital of France?","Paris",List.of("Rome","Berlin","Madrid"),"fixture");
        int correct=-1;
        for(int i=0;i<4;i++) if(q.isCorrect(i)) correct=i;
        check(correct>=0 && q.getOption(correct).equals("Paris"),"Shuffling preserves correct answer");
        check(!q.isCorrect(-1) && !q.isCorrect(4),"Skip and invalid index never score");
        check(QuizService.score(List.of(q,q),List.of(correct,-1))==1,"Score calculates correctly");
        try { new QuizQuestion("Bad","A",List.of("A","B","C"),"fixture"); throw new AssertionError("Duplicate accepted"); }
        catch(InvalidQuizQuestionException e) { check(true,"Duplicate options rejected"); }
        JsonObject payload = new JsonObject(); payload.addProperty("response_code",0);
        JsonArray questions=new JsonArray(); JsonObject item=new JsonObject();
        item.addProperty("question",base64("Café & culture?")); item.addProperty("correct_answer",base64("Paris"));
        JsonArray wrong=new JsonArray(); for(String s:List.of("Rome","Berlin","Madrid")) wrong.add(base64(s));
        item.add("incorrect_answers",wrong); questions.add(item); questions.add(item); questions.add(new JsonObject()); payload.add("results",questions);
        List<QuizQuestion> parsed=QuizApi.parse(payload.toString());
        check(parsed.size()==1 && parsed.get(0).getQuestion().equals("Café & culture?"),"Trivia JSON decode, deduplicate and reject malformed rows");
        try { QuizApi.parse("{\"response_code\":5,\"results\":[]}"); throw new AssertionError("Rate limit ignored"); }
        catch(IllegalStateException e) { check(e.getMessage().contains("rate limit"),"Trivia rate limit handled"); }
        String newsJson="{\"status\":\"ok\",\"articles\":[{\"title\":\"Real title\",\"description\":null,\"source\":{\"name\":\"Publisher\"},\"publishedAt\":\"2026-01-01\",\"url\":\"https://example.com/a\"},{\"title\":\"[Removed]\",\"url\":\"https://example.com/b\"},{\"title\":\"Invalid URL\",\"url\":\"bad\"}]}";
        List<Article> news = new NewsService().parseArticles(newsJson,"search:hello");
        check(news.size()==1 && news.get(0).getCategory().equals("search") && news.get(0).getDescription().equals("No description available."),"News JSON filtering, null handling and search category");
        List<Article> articles=new ArrayList<>();
        for(int i=0;i<5;i++) articles.add(new Article("Title "+i,"Summary "+i,"top","Publisher","2026-01-01","https://example.com/"+i,"GENERAL"));
        List<QuizQuestion> current=QuizApi.fromNews(articles);
        check(current.size()==5 && current.get(0).getCorrect().equals("Title 0"),"News quiz uses real supplied title-summary pairs");
        check(QuizApi.fromNews(articles.subList(0,3)).isEmpty(),"News quiz needs four distinct headlines");
        Map<String,AtomicInteger> calls=new ConcurrentHashMap<>();
        List<Article> fetched=NewsTasks.collect(List.of("national","science","sports","national","finance"),cat->{
            calls.computeIfAbsent(cat,k->new AtomicInteger()).incrementAndGet();
            return List.of(new Article(cat,"summary",cat,"test","date","https://example.com/"+cat,"GENERAL"));
        });
        check(fetched.size()==4 && calls.size()==4 && calls.values().stream().allMatch(n->n.get()==1),"Concurrent queue consumes each unique category exactly once");
        check(NewsTasks.collect(List.of(),cat->List.of()).isEmpty(),"Empty queue returns safely");
        check(new QuizAttempt(1,"general",3,5,"date").getPercentage()==60.0,"Attempt percentage");
        check(new QuizAttempt(2,"general",0,0,"date").getPercentage()==0.0,"Zero denominator handled");
        check(Input.ask(new Scanner("  2  \n"),"Enter choice: ").equals("2"),"CLI choice trims spaces");
        System.out.println("\nAll " + passed + " checks passed.");
    }
}

// Quiz answer evaluation and attempt flow check
