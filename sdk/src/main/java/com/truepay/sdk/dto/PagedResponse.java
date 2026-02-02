package com.truepay.sdk.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class PagedResponse<T> {

    private boolean success;
    private String message;
    private List<T> content;
    private PageMetadata page;
    private LocalDateTime timestamp;

    @Builder.Default
    private List<Link> links = new ArrayList<>();

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PageMetadata {
        private int number;
        private int size;
        private long totalElements;
        private int totalPages;
        private boolean first;
        private boolean last;
    }

    public PagedResponse<T> addLink(Link link) {
        if (this.links == null) {
            this.links = new ArrayList<>();
        }
        this.links.add(link);
        return this;
    }

    public PagedResponse<T> addLink(String rel, String href) {
        return addLink(Link.of(rel, href));
    }

    public PagedResponse<T> addLink(String rel, String href, String method) {
        return addLink(Link.of(rel, href, method));
    }

    public PagedResponse<T> addSelfLink(String href) {
        return addLink(Link.self(href));
    }
}