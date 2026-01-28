package com.truepay.gateway.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.PathItem;
import io.swagger.v3.oas.models.Paths;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.parameters.Parameter;
import io.swagger.v3.oas.models.parameters.RequestBody;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.responses.ApiResponses;
import io.swagger.v3.oas.models.security.OAuthFlow;
import io.swagger.v3.oas.models.security.OAuthFlows;
import io.swagger.v3.oas.models.security.Scopes;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.List;
import java.util.Map;

@Configuration
public class OpenApiConfig {

    @Value("${server.port:8081}")
    private String serverPort;

    @Bean
    @Primary
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("TruePay API Gateway")
                        .version("1.0.0")
                        .description("""
                                API Gateway for TruePay Wallet Service
                                
                                This gateway provides OAuth2 Authentication & Authorization endpoints.
                                
                                ## OAuth2 Flow:
                                1. **Login**: Navigate to `/login` to authenticate
                                2. **Authorize**: Use `/oauth2/authorize` with your client credentials
                                3. **Token**: Exchange authorization code for tokens at `/oauth2/token`
                                
                                ## Available Endpoints:
                                - **OAuth2 Authorization**: Standard OAuth2 authorization endpoints
                                - **Token Management**: Token issuance and introspection
                                """)
                        .contact(new Contact()
                                .name("TruePay Team")
                                .email("support@truepay.com"))
                        .license(new License()
                                .name("Apache 2.0")
                                .url("http://www.apache.org/licenses/LICENSE-2.0.html")))
                .servers(List.of(
                        new Server()
                                .url("http://localhost:" + serverPort)
                                .description("API Gateway")))
                .tags(List.of(
                        new Tag().name("OAuth2 Authorization").description("OAuth2 authorization and authentication endpoints"),
                        new Tag().name("Token Management").description("OAuth2 token management endpoints")))
                .components(new io.swagger.v3.oas.models.Components()
                        .securitySchemes(Map.of(
                                "oauth2", new SecurityScheme()
                                        .type(SecurityScheme.Type.OAUTH2)
                                        .flows(new OAuthFlows()
                                                .authorizationCode(new OAuthFlow()
                                                        .authorizationUrl("http://localhost:" + serverPort + "/oauth2/authorize")
                                                        .tokenUrl("http://localhost:" + serverPort + "/oauth2/token")
                                                        .scopes(new Scopes()
                                                                .addString("openid", "OpenID Connect scope")
                                                                .addString("profile", "User profile access")
                                                                .addString("wallet:read", "Read wallet information")
                                                                .addString("wallet:write", "Modify wallet information")))))))
                .paths(createOAuth2Paths());
    }

    private Paths createOAuth2Paths() {
        Paths paths = new Paths();
        
        // Login endpoint
        paths.addPathItem("/login", new PathItem()
                .get(new Operation()
                        .tags(List.of("OAuth2 Authorization"))
                        .summary("Login Page")
                        .description("Displays the login page for user authentication")
                        .operationId("loginPage")
                        .responses(new ApiResponses()
                                .addApiResponse("200", new ApiResponse()
                                        .description("Login page HTML")))));

        // OAuth2 Authorize endpoint
        paths.addPathItem("/oauth2/authorize", new PathItem()
                .get(new Operation()
                        .tags(List.of("OAuth2 Authorization"))
                        .summary("OAuth2 Authorization Endpoint")
                        .description("Initiates the OAuth2 authorization code flow. Redirects to login if not authenticated.")
                        .operationId("authorize")
                        .parameters(List.of(
                                new Parameter()
                                        .name("response_type")
                                        .in("query")
                                        .required(true)
                                        .description("Must be 'code' for authorization code flow")
                                        .schema(new Schema<String>().type("string").example("code")),
                                new Parameter()
                                        .name("client_id")
                                        .in("query")
                                        .required(true)
                                        .description("The client application ID")
                                        .schema(new Schema<String>().type("string").example("truepay-client")),
                                new Parameter()
                                        .name("redirect_uri")
                                        .in("query")
                                        .required(true)
                                        .description("The URI to redirect after authorization")
                                        .schema(new Schema<String>().type("string").example("http://localhost:3000/callback")),
                                new Parameter()
                                        .name("scope")
                                        .in("query")
                                        .required(false)
                                        .description("Space-separated list of scopes")
                                        .schema(new Schema<String>().type("string").example("openid profile wallet:read")),
                                new Parameter()
                                        .name("state")
                                        .in("query")
                                        .required(false)
                                        .description("CSRF protection state parameter")
                                        .schema(new Schema<String>().type("string"))))
                        .responses(new ApiResponses()
                                .addApiResponse("302", new ApiResponse()
                                        .description("Redirects to login page or redirect_uri with authorization code"))
                                .addApiResponse("400", new ApiResponse()
                                        .description("Invalid request parameters")))));

        // OAuth2 Token endpoint
        paths.addPathItem("/oauth2/token", new PathItem()
                .post(new Operation()
                        .tags(List.of("Token Management"))
                        .summary("OAuth2 Token Endpoint")
                        .description("Exchange authorization code for access token, or refresh an existing token")
                        .operationId("token")
                        .requestBody(new RequestBody()
                                .required(true)
                                .content(new Content()
                                        .addMediaType("application/x-www-form-urlencoded", new MediaType()
                                                .schema(new Schema<>()
                                                        .type("object")
                                                        .addProperty("grant_type", new Schema<String>()
                                                                .type("string")
                                                                .description("authorization_code or refresh_token"))
                                                        .addProperty("code", new Schema<String>()
                                                                .type("string")
                                                                .description("Authorization code (for authorization_code grant)"))
                                                        .addProperty("redirect_uri", new Schema<String>()
                                                                .type("string")
                                                                .description("Must match the redirect_uri used in authorization"))
                                                        .addProperty("refresh_token", new Schema<String>()
                                                                .type("string")
                                                                .description("Refresh token (for refresh_token grant)"))
                                                        .addProperty("client_id", new Schema<String>()
                                                                .type("string")
                                                                .description("Client ID"))
                                                        .addProperty("client_secret", new Schema<String>()
                                                                .type("string")
                                                                .description("Client secret"))))))
                        .responses(new ApiResponses()
                                .addApiResponse("200", new ApiResponse()
                                        .description("Token response")
                                        .content(new Content()
                                                .addMediaType("application/json", new MediaType()
                                                        .schema(new Schema<>()
                                                                .type("object")
                                                                .addProperty("access_token", new Schema<String>().type("string"))
                                                                .addProperty("token_type", new Schema<String>().type("string").example("Bearer"))
                                                                .addProperty("expires_in", new Schema<Integer>().type("integer"))
                                                                .addProperty("refresh_token", new Schema<String>().type("string"))
                                                                .addProperty("scope", new Schema<String>().type("string"))))))
                                .addApiResponse("400", new ApiResponse()
                                        .description("Invalid grant or request"))
                                .addApiResponse("401", new ApiResponse()
                                        .description("Invalid client credentials")))));

        // Token introspection endpoint
        paths.addPathItem("/oauth2/introspect", new PathItem()
                .post(new Operation()
                        .tags(List.of("Token Management"))
                        .summary("Token Introspection")
                        .description("Introspect an access token to determine its validity and metadata")
                        .operationId("introspect")
                        .requestBody(new RequestBody()
                                .required(true)
                                .content(new Content()
                                        .addMediaType("application/x-www-form-urlencoded", new MediaType()
                                                .schema(new Schema<>()
                                                        .type("object")
                                                        .addProperty("token", new Schema<String>()
                                                                .type("string")
                                                                .description("The token to introspect"))))))
                        .responses(new ApiResponses()
                                .addApiResponse("200", new ApiResponse()
                                        .description("Token introspection response")
                                        .content(new Content()
                                                .addMediaType("application/json", new MediaType()
                                                        .schema(new Schema<>()
                                                                .type("object")
                                                                .addProperty("active", new Schema<Boolean>().type("boolean"))
                                                                .addProperty("sub", new Schema<String>().type("string"))
                                                                .addProperty("client_id", new Schema<String>().type("string"))
                                                                .addProperty("exp", new Schema<Integer>().type("integer"))
                                                                .addProperty("scope", new Schema<String>().type("string")))))))));

        // Token revocation endpoint
        paths.addPathItem("/oauth2/revoke", new PathItem()
                .post(new Operation()
                        .tags(List.of("Token Management"))
                        .summary("Token Revocation")
                        .description("Revoke an access token or refresh token")
                        .operationId("revoke")
                        .requestBody(new RequestBody()
                                .required(true)
                                .content(new Content()
                                        .addMediaType("application/x-www-form-urlencoded", new MediaType()
                                                .schema(new Schema<>()
                                                        .type("object")
                                                        .addProperty("token", new Schema<String>()
                                                                .type("string")
                                                                .description("The token to revoke"))
                                                        .addProperty("token_type_hint", new Schema<String>()
                                                                .type("string")
                                                                .description("access_token or refresh_token"))))))
                        .responses(new ApiResponses()
                                .addApiResponse("200", new ApiResponse()
                                        .description("Token revoked successfully")))));

        // JWKS endpoint
        paths.addPathItem("/oauth2/jwks", new PathItem()
                .get(new Operation()
                        .tags(List.of("Token Management"))
                        .summary("JSON Web Key Set")
                        .description("Returns the public keys used to verify JWT tokens")
                        .operationId("jwks")
                        .responses(new ApiResponses()
                                .addApiResponse("200", new ApiResponse()
                                        .description("JWKS response")
                                        .content(new Content()
                                                .addMediaType("application/json", new MediaType()
                                                        .schema(new Schema<>()
                                                                .type("object")
                                                                .addProperty("keys", new Schema<>()
                                                                        .type("array")))))))));

        // OpenID Connect UserInfo endpoint
        paths.addPathItem("/userinfo", new PathItem()
                .get(new Operation()
                        .tags(List.of("OAuth2 Authorization"))
                        .summary("OpenID Connect UserInfo")
                        .description("Returns claims about the authenticated user. Requires a valid access token.")
                        .operationId("userinfo")
                        .responses(new ApiResponses()
                                .addApiResponse("200", new ApiResponse()
                                        .description("User info response")
                                        .content(new Content()
                                                .addMediaType("application/json", new MediaType()
                                                        .schema(new Schema<>()
                                                                .type("object")
                                                                .addProperty("sub", new Schema<String>().type("string"))
                                                                .addProperty("name", new Schema<String>().type("string"))
                                                                .addProperty("email", new Schema<String>().type("string"))))))
                                .addApiResponse("401", new ApiResponse()
                                        .description("Unauthorized - invalid or missing token")))));

        return paths;
    }
}
