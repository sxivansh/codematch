package com.example.codematch.user;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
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
            @NotNull @Size(max = 8) List<@NotBlank @Size(max = 24) @Pattern(regexp = "[^,]*") String> skills,
            @NotNull @Size(max = 5) List<@NotBlank @Size(max = 200) String> links,
            boolean emailOptIn) {
    }

    record Report(@NotNull @Positive Long userId,
            @NotNull @Pattern(regexp = "spam|fake|abuse|other") String reason) {
    }

    record Hide(@NotNull @Positive Long userId) {
    }

    record Token(String token) {
    }

    record Options(boolean github, boolean email) {
    }

    record Profile(long id, String displayName, String headline, String bio, List<String> skills,
            List<String> links, String github, String avatarUrl, boolean sample) {
        static Profile of(Account a) {
            return new Profile(a.id, a.displayName, a.headline, a.bio, split(a.skills, ","), split(a.links, "\n"),
                    a.githubLogin, a.avatarUrl, a.sample);
        }

        private static List<String> split(String value, String by) {
            return value.isEmpty() ? List.of() : Arrays.asList(value.split(by));
        }
    }

    /** The signed-in person's own view, which includes the private fields. */
    record Me(Profile profile, boolean verified, String email, boolean emailOptIn) {
        static Me of(Account a) {
            return new Me(Profile.of(a), a.verified(), a.email, a.emailOptIn);
        }
    }

    private final AccountRepository accounts;
    private final BlockRepository blocks;
    private final Visibility visibility;
    private final Accounts shared;
    private final PasswordEncoder passwords;
    private final long maxGuests;
    private final Options options;
    private final String dummyHash;

    UserController(AccountRepository accounts, BlockRepository blocks, Visibility visibility, Accounts shared,
            PasswordEncoder passwords,
            @Value("${codematch.max-accounts:10000}") long maxGuests,
            @Value("${codematch.github.client-id:}") String githubClientId,
            @Value("${codematch.mail.api-key:}") String mailKey) {
        this.accounts = accounts;
        this.blocks = blocks;
        this.visibility = visibility;
        this.shared = shared;
        this.passwords = passwords;
        this.maxGuests = maxGuests;
        this.options = new Options(!githubClientId.isBlank(), !mailKey.isBlank());
        this.dummyHash = passwords.encode(UUID.randomUUID().toString());
    }

    @GetMapping("/options")
    Options options() {
        return options;
    }

    @PostMapping("/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    Token register(@Valid @RequestBody Register in) {
        // guest accounts are throwaway: when the limit is reached, the oldest one makes room
        if (accounts.countByGithubIdIsNullAndSampleFalse() >= maxGuests) {
            accounts.findFirstByGithubIdIsNullAndSampleFalseOrderById().ifPresent(this::remove);
        }
        Account account;
        try {
            account = accounts.saveAndFlush(
                    new Account(in.username(), passwords.encode(in.password()), in.displayName().strip()));
        } catch (DataIntegrityViolationException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That username is taken");
        }
        shared.announce(account);
        return new Token(shared.token(account.id));
    }

    @PostMapping("/auth/login")
    Token login(@Valid @RequestBody Login in) {
        Account account = accounts.findByUsername(in.username()).orElse(null);
        // always run the hash check, so response time does not reveal which usernames exist
        boolean ok = passwords.matches(in.password(), account == null ? dummyHash : account.passwordHash);
        if (account == null || !ok) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Wrong username or password");
        }
        return new Token(shared.token(account.id));
    }

    @GetMapping("/users/me")
    Me me(@AuthenticationPrincipal Jwt token) {
        return Me.of(current(token));
    }

    @PutMapping("/users/me")
    Me update(@AuthenticationPrincipal Jwt token, @Valid @RequestBody ProfileUpdate in) {
        Account account = current(token);
        List<String> links = in.links().stream().map(String::strip).toList();
        if (!links.stream().allMatch(LinkRules::allowed)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported link");
        }
        account.displayName = in.displayName().strip();
        account.headline = in.headline().strip();
        account.bio = in.bio().strip();
        account.skills = String.join(",", in.skills().stream().map(String::strip).toList());
        account.links = String.join("\n", links);
        account.emailOptIn = in.emailOptIn() && account.email != null;
        return Me.of(accounts.save(account));
    }

    @DeleteMapping("/users/me")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@AuthenticationPrincipal Jwt token) {
        remove(current(token));
    }

    private void remove(Account account) {
        blocks.deleteAll(blocks.findByOwnerIdOrTargetId(account.id, account.id));
        accounts.delete(account);
    }

    @GetMapping("/users")
    List<Profile> discover(@AuthenticationPrincipal Jwt token) {
        Account me = current(token);
        Set<Long> hidden = visibility.hiddenFrom(me.id);
        List<Account> candidates = new java.util.ArrayList<>(
                me.verified() ? accounts.findTop200ByGithubIdNotNullOrderByIdDesc() : List.of());
        candidates.addAll(accounts.findBySampleTrueOrderById()); // real people first, then samples
        return candidates.stream().filter(a -> visibility.canSee(me, a, hidden)).map(Profile::of).toList();
    }

    @GetMapping("/users/by-ids")
    List<Profile> byIds(@AuthenticationPrincipal Jwt token, @RequestParam List<Long> ids) {
        if (ids.size() > 50) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Too many ids");
        }
        Account me = current(token);
        Set<Long> hidden = visibility.hiddenFrom(me.id);
        return accounts.findAllById(ids).stream().filter(a -> visibility.canSee(me, a, hidden))
                .map(Profile::of).toList();
    }

    @PostMapping("/blocks")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void hide(@AuthenticationPrincipal Jwt token, @Valid @RequestBody Hide in) {
        block(current(token), in.userId(), null);
    }

    @PostMapping("/reports")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void report(@AuthenticationPrincipal Jwt token, @Valid @RequestBody Report in) {
        Account me = current(token);
        // only reports from GitHub-verified people count, so throwaway accounts cannot remove someone
        block(me, in.userId(), me.verified() ? in.reason() : null);
    }

    private void block(Account me, long target, String reason) {
        if (me.id == target || !accounts.existsById(target)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No such profile");
        }
        Block block = blocks.findByOwnerIdAndTargetId(me.id, target).orElseGet(() -> new Block(me.id, target));
        if (reason != null) {
            block.reason = reason;
        }
        blocks.save(block);
    }

    private Account current(Jwt token) {
        return accounts.findById(Long.parseLong(token.getSubject()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }
}
