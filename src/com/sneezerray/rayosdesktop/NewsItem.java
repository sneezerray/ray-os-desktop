package com.sneezerray.rayosdesktop;

public class NewsItem {
    public final String title;
    public final String link;
    public final String imageUrl;
    public final String source;
    public final String date;
    public NewsItem(String title, String link, String imageUrl, String source, String date) {
        this.title = title == null ? "" : title.trim();
        this.link = link == null ? "" : link.trim();
        this.imageUrl = imageUrl == null ? "" : imageUrl.trim();
        this.source = source == null ? "" : source.trim();
        this.date = date == null ? "" : date.trim();
    }
}
