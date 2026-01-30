package com.truepay.gateway.dto.response;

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
public class ApiResponse<T> {

    private boolean success;
    private String message;
    private T data;
    private LocalDateTime timestamp;

    @Builder.Default
    private List<Link> links = new ArrayList<>();

    public static <T> ApiResponse<T> success(T data) {
        return new ApiResponse<>(
                true,
                "Operation successful",
                data,
                LocalDateTime.now(),
                new ArrayList<>()
        );
    }

    public static <T> ApiResponse<T> success(String message, T data) {
        return new ApiResponse<>(
                true,
                message,
                data,
                LocalDateTime.now(),
                new ArrayList<>()
        );
    }

    public static <T> ApiResponse<T> error(String message) {
        return new ApiResponse<>(
                false,
                message,
                null,
                LocalDateTime.now(),
                null
        );
    }

    public ApiResponse<T> addLink(Link link) {
        if (this.links == null) {
            this.links = new ArrayList<>();
        }
        this.links.add(link);
        return this;
    }

    public ApiResponse<T> addLink(String rel, String href) {
        return addLink(Link.of(rel, href));
    }

    public ApiResponse<T> addLink(String rel, String href, String method) {
        return addLink(Link.of(rel, href, method));
    }

    public ApiResponse<T> addSelfLink(String href) {
        return addLink(Link.self(href));
    }
}