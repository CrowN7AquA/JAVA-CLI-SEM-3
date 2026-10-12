package com.nowline;

public class Article implements Comparable<Article> {
    private final int id;
    private final String title;
    private final String description;
    private final String category;
    private final String source;
    private final String date;
    private final String url;
    private final String importance;

    public Article(String title, String description, String category,
                   String source, String date, String url, String importance) {
        this(-1, title, description, category, source, date, url, importance);
    }

    public Article(int id, String title, String description, String category,
                   String source, String date, String url, String importance) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.category = category;
        this.source = source;
        this.date = date;
        this.url = url;
        this.importance = importance;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCategory() { return category; }
    public String getSource() { return source; }
    public String getDate() { return date; }
    public String getUrl() { return url; }
    public String getImportance() { return importance; }

    @Override
    public int compareTo(Article other) {
        return title.compareToIgnoreCase(other.title);
    }
}
