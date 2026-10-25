package com.nowline;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;
import java.util.TreeMap;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

public class NewsService {
    private final Map<Integer, Article> currentArticles = new HashMap<>();
    private final String apiKey = System.getenv("NEWS_API_KEY");

    public void showNews(String category, int userId, Scanner sc) {
        List<Article> articles = processArticles(fetch(category));
        cacheArticles(articles);
        showArticleList(articles, userId, sc);
    }

    public void showPreferenceNews(int userId, Scanner sc) {
        List<String> preferences = loadPreferences(userId);
        if (preferences.isEmpty()) {
            System.out.println("No news preferences saved. Open Settings and choose your interests first.");
            return;
        }

        System.out.println("\n========== NEWS BASED ON YOUR PREFERENCES ==========");
        System.out.println("Interests: " + String.join(", ", preferences));

        List<Article> articles = processArticles(NewsTasks.collect(preferences, this::fetchLive));
        if (articles.isEmpty()) {
            System.out.println("Live preference news unavailable; looking for cached matches.");
            for (String category : preferences) articles.addAll(cached(category));
            articles = processArticles(articles);
        }
        cacheArticles(articles);
        showArticleList(articles, userId, sc);
    }

    private List<String> loadPreferences(int userId) {
        List<String> preferences = new ArrayList<>();
        String sql = "SELECT category FROM user_preferences WHERE user_id=? ORDER BY category";
        try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) preferences.add(rs.getString("category"));
            }
        } catch (SQLException e) {
            System.out.println("Could not load preferences: " + e.getMessage());
        }
        return preferences;
    }

    public void refreshForAdmin(String category) {
        List<Article> articles = processArticles(fetch(category));
        cacheArticles(articles);
        System.out.println("Refresh finished; available articles: " + articles.size());
    }

    private void showArticleList(List<Article> articles, int userId, Scanner sc) {
        if (articles.isEmpty()) {
            System.out.println("No articles available. Check internet/API settings.");
            return;
        }

        currentArticles.clear();
        int number = 1;
        for (Article article : articles) {
            currentArticles.put(number, article);
            System.out.println("\n" + number + ". [" + article.getImportance() + "] " + article.getTitle());
            System.out.println(article.getDescription());
            System.out.println("Category: " + article.getCategory() + " | Source: " + article.getSource());
            System.out.println("Published: " + article.getDate());
            System.out.println("Read more: " + article.getUrl());
            number++;
        }

        while (true) {
        System.out.println("\nActions: B <number> = bookmark | F <number> = favourite | 0 = back");
        System.out.print("Enter action: ");
        String action = sc.nextLine().trim().toUpperCase(Locale.ROOT);
        if (action.equals("0") || action.isEmpty()) return;

        String[] parts = action.split("\\s+");
        if (parts.length != 2 || !(parts[0].equals("B") || parts[0].equals("F"))) {
            System.out.println("Invalid action. Example: B 2 or F 3.");
            continue;
        }

        try {
            int selected = Integer.parseInt(parts[1]);
            Article article = currentArticles.get(selected);
            if (article == null) {
                System.out.println("Article number not found.");
            } else if (parts[0].equals("B")) {
                new BookmarkService().save(userId, article);
            } else {
                new FavoriteService().save(userId, article);
            }
        } catch (NumberFormatException e) {
            System.out.println("Enter a valid article number.");
        }
        }
    }

    public void search(int userId, Scanner sc) {
        System.out.print("Search keyword: ");
        String keyword = sc.nextLine().trim();
        if (keyword.isEmpty()) return;
        if (keyword.length() > 100) keyword = keyword.substring(0, 100);
        showNews("search:" + keyword, userId, sc);
    }

    public void dailyBriefing(int userId) {
        List<Article> articles = processArticles(fetch("top"));
        cacheArticles(articles);
        System.out.println("\n========== DAILY BRIEFING ==========");
        if (articles.isEmpty()) {
            System.out.println("No current headlines available.");
            return;
        }

        Map<String, Integer> counts = new TreeMap<>();
        for (Article article : articles) {
            counts.put(article.getCategory(), counts.getOrDefault(article.getCategory(), 0) + 1);
            System.out.println("[" + article.getImportance() + "] " + article.getTitle());
            System.out.println("  " + article.getSource() + " | " + article.getDate());
        }
        System.out.println("\nDisplayed article count:");
        counts.forEach((category, count) -> System.out.println(category + ": " + count));
    }

    private List<Article> processArticles(List<Article> articles) {
        Map<String, Article> unique = new LinkedHashMap<>();
        for (Article article : articles) unique.putIfAbsent(article.getUrl(), article);
        List<Article> result = new ArrayList<>(unique.values());
        result.sort(java.util.Comparator.comparing(Article::getDate).reversed().thenComparing(Article::getTitle));
        return result;
    }

    private List<Article> fetch(String category) {
        List<Article> live = fetchLive(category);
        if (!live.isEmpty()) return live;
        System.out.println("Live news unavailable. Showing cached results, if any (not necessarily current).");
        return cached(category);
    }

    private List<Article> cached(String category) {
        try {
            return new ArticleRepository().findAll().stream()
                    .filter(a -> !"NOWLINE Demo".equals(a.getSource()))
                    .filter(a -> category.equals("top") || (category.startsWith("search:")
                        ? (a.getTitle()+" "+a.getDescription()).toLowerCase(Locale.ROOT).contains(category.substring(7).toLowerCase(Locale.ROOT))
                        : category.equals(a.getCategory())))
                    .limit(10).collect(java.util.stream.Collectors.toCollection(ArrayList::new));
        } catch (SQLException e) { System.out.println("Cache unavailable: " + e.getMessage()); return new ArrayList<>(); }
    }

    List<Article> fetchLive(String category) {
        if (apiKey == null || apiKey.isBlank()) { System.out.println("NEWS_API_KEY not configured."); return List.of(); }
        try {
            String term = switch(category) {
                case "top" -> "world OR India"; case "national" -> "India"; case "international" -> "world";
                case "awards" -> "awards OR achievements"; case "science" -> "science OR technology";
                case "finance" -> "business OR finance"; case "politics" -> "politics OR government";
                default -> category.startsWith("search:") ? category.substring(7) : category;
            };
            String url = "https://newsapi.org/v2/everything?q=" + URLEncoder.encode(term, StandardCharsets.UTF_8)
                    + "&language=en&sortBy=publishedAt&pageSize=10";
            HttpRequest request = HttpRequest.newBuilder(URI.create(url)).header("X-Api-Key",apiKey)
                    .timeout(java.time.Duration.ofSeconds(45)).GET().build();
            HttpResponse<String> response = HttpClient.newBuilder().connectTimeout(java.time.Duration.ofSeconds(30)).build()
                    .send(request,HttpResponse.BodyHandlers.ofString());
            if (response.statusCode()!=200) { System.out.println("NewsAPI HTTP " + response.statusCode()); return List.of(); }
            return parseArticles(response.body(), category);
        } catch (InterruptedException e) { Thread.currentThread().interrupt(); return List.of(); }
        catch (Exception e) { System.out.println("Could not fetch live news: " + e.getClass().getSimpleName()); return List.of(); }
    }

    List<Article> parseArticles(String body, String category) {
        JsonObject data = JsonParser.parseString(body).getAsJsonObject();
        if (!"ok".equals(value(data,"status",""))) return List.of();
        JsonArray list=data.getAsJsonArray("articles");
        List<Article> result=new ArrayList<>();
        for(int i=0;i<list.size();i++) {
            if(!list.get(i).isJsonObject()) continue;
            JsonObject item=list.get(i).getAsJsonObject();
            String title=value(item,"title", ""), url=value(item,"url", "");
            if(title.isBlank() || title.equals("[Removed]") || url.length()>700 || !(url.startsWith("https://")||url.startsWith("http://"))) continue;
            String description=value(item,"description", "No description available.");
            JsonObject publisher=item.has("source") && item.get("source").isJsonObject()?item.getAsJsonObject("source"):null;
            String source=publisher==null?"Unknown":value(publisher,"name","Unknown");
            String date=value(item,"publishedAt", "Unknown");
            String label=category.startsWith("search:")?"search":category;
            result.add(new Article(shorten(title,500),shorten(description,12000),label,shorten(source,150),shorten(date,80),url,classify(title)));
        }
        return processArticles(result);
    }
    private static String value(JsonObject obj,String key,String fallback) {
        JsonElement element=obj.get(key);
        return element!=null && element.isJsonPrimitive()?element.getAsString():fallback;
    }
    private String shorten(String s,int max) { return s.length()>max?s.substring(0,max):s; }

    private String classify(String title) {
        String text = title.toLowerCase(Locale.ROOT);
        if (text.contains("breaking") || text.contains("crisis") || text.contains("attack")) return "BREAKING";
        if (text.contains("government") || text.contains("election") || text.contains("court") || text.contains("summit"))
            return "HIGH PRIORITY";
        return "GENERAL";
    }

    private void cacheArticles(List<Article> articles) {
        if (articles.isEmpty()) return;
        String sql = "INSERT INTO articles(title,description,category,source,published_at,url,importance) " +
                     "VALUES(?,?,?,?,?,?,?) ON DUPLICATE KEY UPDATE " +
                     "title=VALUES(title),description=VALUES(description)," +
                     "category=IF(category='search',VALUES(category),category),source=VALUES(source),published_at=VALUES(published_at),importance=VALUES(importance)";
        try (java.sql.Connection c = DB.open(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (Article article : articles) {
                ps.setString(1, article.getTitle());
                ps.setString(2, article.getDescription());
                ps.setString(3, article.getCategory());
                ps.setString(4, article.getSource());
                ps.setString(5, article.getDate());
                ps.setString(6, article.getUrl());
                ps.setString(7, article.getImportance());
                ps.addBatch();
            }
            ps.executeBatch();
        } catch (SQLException e) {
            System.out.println("Article cache could not be saved: " + e.getMessage());
        }
    }
}
