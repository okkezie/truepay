package com.truepay.sdk.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
public class Link {

    private String rel;
    private String href;
    private String method;

    public Link(String rel, String href, String method) {
        this.rel = rel;
        this.href = href;
        this.method = method;
    }

    public static Link of(String rel, String href) {
        return new Link(rel, href, "GET");
    }

    public static Link of(String rel, String href, String method) {
        return new Link(rel, href, method);
    }

    public static Link self(String href) {
        return of("self", href, "GET");
    }

    public static Link self(String href, String method) {
        return of("self", href, method);
    }
}