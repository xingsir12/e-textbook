package ru.xing.springcourse.models;

import jakarta.persistence.*;

@Entity
@Table(name = "content_block")
public class ContentBlock {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ManyToOne
    @JoinColumn(name = "chapter_id", referencedColumnName = "id")
    private Chapter chapter;

    @Column(name = "content_type")
    private String contentType; // text, html, code

    @Column(name = "content", columnDefinition = "TEXT")
    private String content;

    public ContentBlock(int id, Chapter chapter, String contentType, String content) {
        this.id = id;
        this.chapter = chapter;
        this.contentType = contentType;
        this.content = content;
    }

    public ContentBlock() {
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public Chapter getChapter() {
        return chapter;
    }

    public void setChapter(Chapter chapter) {
        this.chapter = chapter;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

}





