package com.example.codematch.user;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.security.config.oauth2.client.CommonOAuth2Provider;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.registration.InMemoryClientRegistrationRepository;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.web.client.RestClient;

import com.example.codematch.common.LoginSetup;

/** "Sign in with GitHub". Switched on only when a client id is configured. */
@Configuration
@ConditionalOnExpression("!'${codematch.github.client-id:}'.isBlank()")
class GithubLogin {

    private static final ParameterizedTypeReference<List<Map<String, Object>>> LIST = new ParameterizedTypeReference<>() {
    };

    @Bean
    ClientRegistrationRepository githubRegistration(
            @Value("${codematch.github.client-id}") String id,
            @Value("${codematch.github.client-secret}") String secret,
            @Value("${codematch.github.web-url:https://github.com}") String web,
            @Value("${codematch.github.api-url:https://api.github.com}") String api,
            @Value("${codematch.github.redirect-uri:{baseUrl}/login/oauth2/code/{registrationId}}") String redirect) {
        return new InMemoryClientRegistrationRepository(CommonOAuth2Provider.GITHUB.getBuilder("github")
                .clientId(id).clientSecret(secret).redirectUri(redirect)
                .scope("read:user", "user:email")
                .authorizationUri(web + "/login/oauth/authorize")
                .tokenUri(web + "/login/oauth/access_token")
                .userInfoUri(api + "/user")
                .build());
    }

    @Bean
    LoginSetup githubSignIn(AccountRepository accounts, Accounts shared, PasswordEncoder passwords,
            @Value("${codematch.github.api-url:https://api.github.com}") String api) {
        RestClient github = RestClient.builder().baseUrl(api).build();
        DefaultOAuth2UserService standard = new DefaultOAuth2UserService();
        return http -> http.oauth2Login(login -> login
                .loginPage("/")
                .userInfoEndpoint(u -> u.userService(request -> {
                    OAuth2User user = standard.loadUser(request);
                    long id = save(user, request, github, accounts, shared, passwords);
                    return new DefaultOAuth2User(user.getAuthorities(), Map.of("accountId", id), "accountId");
                }))
                // hand our own token to the page in the URL fragment, which is never sent to a server
                .successHandler((request, response, auth) -> {
                    long id = ((Number) ((OAuth2User) auth.getPrincipal()).getAttribute("accountId")).longValue();
                    var session = request.getSession(false);
                    if (session != null) {
                        session.invalidate();
                    }
                    response.sendRedirect("/#token=" + shared.token(id));
                })
                .failureHandler((request, response, error) -> response.sendRedirect("/#error=github")));
    }

    private long save(OAuth2User user, OAuth2UserRequest request, RestClient github, AccountRepository accounts,
            Accounts shared, PasswordEncoder passwords) {
        Number githubId = user.getAttribute("id");
        Number repositories = user.getAttribute("public_repos");
        if (githubId == null || repositories == null || repositories.intValue() < 1) {
            throw new OAuth2AuthenticationException(new OAuth2Error("not_a_developer"),
                    "A public repository is needed");
        }
        String token = request.getAccessToken().getTokenValue();
        String login = user.getAttribute("login");
        Account account = accounts.findByGithubId(githubId.longValue()).orElse(null);
        boolean first = account == null;
        if (first) {
            // ':' is not allowed in guest usernames, so nobody can register this name in advance
            account = new Account("gh:" + githubId.longValue(), passwords.encode(UUID.randomUUID().toString()),
                    cut(user.getAttribute("name") == null ? login : user.getAttribute("name"), 40));
            account.githubId = githubId.longValue();
            account.headline = cut(repositories.intValue() + " public repositories", 60);
            account.bio = cut(user.getAttribute("bio"), 300);
            account.skills = cut(languages(github, token), 250);
        }
        account.githubLogin = login;
        account.avatarUrl = user.getAttribute("avatar_url");
        account.email = verifiedEmail(github, token);
        account = accounts.save(account);
        if (first) {
            shared.announce(account);
        }
        return account.id;
    }

    /** The languages used most across the person's own repositories. */
    private String languages(RestClient github, String token) {
        List<Map<String, Object>> repos = github.get()
                .uri("/user/repos?visibility=public&affiliation=owner&sort=pushed&per_page=100")
                .header("Authorization", "Bearer " + token).retrieve().body(LIST);
        Map<String, Long> counts = repos.stream()
                .filter(r -> !Boolean.TRUE.equals(r.get("fork")) && r.get("language") != null)
                .collect(Collectors.groupingBy(r -> (String) r.get("language"), LinkedHashMap::new,
                        Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue(Comparator.reverseOrder()))
                .limit(5).map(Map.Entry::getKey).collect(Collectors.joining(","));
    }

    private String verifiedEmail(RestClient github, String token) {
        try {
            return github.get().uri("/user/emails").header("Authorization", "Bearer " + token).retrieve().body(LIST)
                    .stream()
                    .filter(e -> Boolean.TRUE.equals(e.get("primary")) && Boolean.TRUE.equals(e.get("verified")))
                    .map(e -> (String) e.get("email")).findFirst().orElse(null);
        } catch (RuntimeException unavailable) {
            return null; // signing in still works, only email notifications are unavailable
        }
    }

    private static String cut(String value, int length) {
        if (value == null) {
            return "";
        }
        String clean = value.strip();
        return clean.length() <= length ? clean : clean.substring(0, length);
    }
}
