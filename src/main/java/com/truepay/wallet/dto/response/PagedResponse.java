package com.truepay.wallet.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Page;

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

    public static <T> PagedResponse<T> of(Page<T> page, String baseUrl) {
        PagedResponse<T> response = PagedResponse.<T>builder()
                .success(true)
                .message("Operation successful")
                .content(page.getContent())
                .page(PageMetadata.builder()
                        .number(page.getNumber())
                        .size(page.getSize())
                        .totalElements(page.getTotalElements())
                        .totalPages(page.getTotalPages())
                        .first(page.isFirst())
                        .last(page.isLast())
                        .build())
                .timestamp(LocalDateTime.now())
                .links(new ArrayList<>())
                .build();
        
        // Add pagination links
        response.addSelfLink(baseUrl + "?page=" + page.getNumber() + "&size=" + page.getSize());
        
        if (!page.isFirst()) {
            response.addLink("first", baseUrl + "?page=0&size=" + page.getSize());
            response.addLink("prev", baseUrl + "?page=" + (page.getNumber() - 1) + "&size=" + page.getSize());
        }
        
        if (!page.isLast()) {
            response.addLink("next", baseUrl + "?page=" + (page.getNumber() + 1) + "&size=" + page.getSize());
            response.addLink("last", baseUrl + "?page=" + (page.getTotalPages() - 1) + "&size=" + page.getSize());
        }
        
        return response;
    }

    public static <T> PagedResponse<T> of(String message, Page<T> page, String baseUrl) {
        PagedResponse<T> response = of(page, baseUrl);
        response.setMessage(message);
        return response;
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