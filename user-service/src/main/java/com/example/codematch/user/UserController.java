package com.example.codematch.user;

import java.time.Duration;
import java.time.Instant;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import com.example.codematch.common.EventPublisher;
import com.example.codematch.common.Events;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

@RestController
@RequestMapping("/api")
class UserController {

    record Register(@NotNull @Pattern(regexp = "[a-z0-9_]{3,20}") String username,
            @NotNull @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 40) String displayName) {
    }

    record Login(@NotNull @Size(max = 20) String username, @NotNull @Size(max = 72) String password) {
    }

    record ProfileUpdate(@NotBlank @Size(max = 40) String displayName,
            @NotNull @Size(max = 60) String headline,
            @NotNull @Size(max = 300) String bio,
            @NotNull @Size(max = 8) List<@NotBlank @Size(max = 24) @Pattern(regexp = "[^,]*") String> skills) {
    }

    record Token(String token) {
    }

    record Profile(long id, String displayName, String headline, String bio, List<String> skills, boolean sample) {
        static Profile of(Account a) {
            List<String> skills = a.skills.isEmpty() ? List.of() : Arrays.asList(a.skills.split(","));
            return new Profile(a.id, a.displayName, a.headline, a.bio, skills, a.sample);
        }
    }

    private final AccountRepository accounts;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwt;
    private final EventPublisher events;
    private final boolean samplesOnly;
    private final long maxAccounts;
    private final String dummyHash;

    UserController(AccountRepository accounts, PasswordEncoder passwords, JwtEncoder jwt, EventPublisher events,
            @Value("${codematch.discover-samples-only:false}") boolean samplesOnly,
            @Value("${codematch.max-accounts:10000}") long maxAccounts) {
        this.accounts = accounts;
        this.passwords = passwords;
        this.jwt = jwt;
        this.events = events;
        this.samplesOnly = samplesOnly;
        this.maxAccounts = maxAccounts;
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Token register(@Valid @RequestBody Register in) {
        if (accounts.count() >= maxAccounts) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "This demo is full");
        }
        Account account;
        try {
            account = accounts.saveAndFlush(
                    new Account(in.username(), passwords.encode(in.password()), in.displayName().strip()));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is taken");
        }
        // every other sample profile already likes the newcomer
        List<Account> samples = accounts.findBySampleTrueOrderById();
        List<Long> likedBy = java.util.stream.IntStream.range(0, samples.size())
                .filter(i -> i % 2 == 0).mapToObj(i -> samples.get(i).id).toList();
        events.publish(Events.USER_REGISTERED, String.valueOf(account.id),
                new Events.UserRegistered(account.id, likedBy));
        return tokenFor(account);
    }

    @PostMapping("/auth/login")
    Token login(@Valid @RequestBody Login in) {
        Account account = accounts.findByUsername(in.username()).orElse(null);
        // always run the hash check, so response time does not reveal which usernames exist
        boolean ok = passwords.matches(in.password(), account == null ? dummyHash : account.passwordHash);
        if (account == null || !ok) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong username or password");
        }
        return tokenFor(account);
    }

    @GetMapping("/users/me")
    Profile me(@AuthenticationPrincipal Jwt token) {
        return Profile.of(current(token));
    }

    @PutMapping("/users/me")
    Profile update(@AuthenticationPrincipal Jwt token, @Valid @RequestBody ProfileUpdate in) {
        Account account = current(token);
        account.displayName = in.displayName().strip();
        account.headline = in.headline().strip();
        account.bio = in.bio().strip();
        account.skills = String.join(",", in.skills().stream().map(String::strip).toList());
        return Profile.of(accounts.save(account));
    }

    @GetMapping("/users")
    List<Profile> discover(@AuthenticationPrincipal Jwt token) {
        long me = Long.parseLong(token.getSubject());
        var found = samplesOnly ? accounts.findTop50BySampleTrueAndIdNotOrderById(me)
                : accounts.findTop50ByIdNotOrderById(me);
        return found.stream().map(Profile::of).toList();
    }

    @GetMapping("/users/by-ids")
    List<Profile> byIds(@RequestParam List<Long> ids) {
        if (ids.size() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Too many ids");
        }
        return accounts.findAllById(ids).stream().map(Profile::of).toList();
    }

    private Account current(Jwt token) {
        return accounts.findById(Long.parseLong(token.getSubject()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    private Token tokenFor(Account account) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder().subject(String.valueOf(account.id))
                .issuedAt(now).expiresAt(now.plus(Duration.ofHours(2))).build();
        return new Token(jwt.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
                .getTokenValue());
    }
}
