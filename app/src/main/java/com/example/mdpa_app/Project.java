package com.example.mdpa_app;

public class Project {

    private int id;
    private String title;
    private String type;
    private String content;

    public Project(int id, String title, String type, String content) {
        this.id = id;
        this.title = title;
        this.type = type;
        this.content = content;
    }

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getType() { return type; }
    public String getContent() { return content; }
}