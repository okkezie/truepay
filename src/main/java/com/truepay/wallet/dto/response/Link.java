package com.truepay.wallet.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Link {
    
    private String rel;
    private String href;
    private String method;
    
    public static Link of(String rel, String href) {
        return Link.builder()
                .rel(rel)
                .href(href)
                .method("GET")
                .build();
    }
    
    public static Link of(String rel, String href, String method) {
        return Link.builder()
                .rel(rel)
                .href(href)
                .method(method)
                .build();
    }
    
    public static Link self(String href) {
        return of("self", href, "GET");
    }
    
    public static Link self(String href, String method) {
        return of("self", href, method);
    }
}