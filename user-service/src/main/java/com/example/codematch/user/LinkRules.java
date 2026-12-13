package com.example.codematch.user;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;
import java.util.Set;

/** Only well-known developer sites over https, so a profile cannot link to an arbitrary page. */
final class LinkRules {

    private static final Set<String> HOSTS = Set.of("github.com", "gitlab.com", "bitbucket.org",
            "stackoverflow.com", "leetcode.com", "codeforces.com", "codechef.com", "hackerrank.com",
            "kaggle.com", "dev.to", "medium.com", "linkedin.com", "in.linkedin.com");

    private LinkRules() {
    }

    static boolean allowed(String link) {
        try {
            URI uri = new URI(link);
            if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null
                    || uri.getPort() != -1 || uri.getPath() == null || uri.getPath().length() < 2) {
                return false;
            }
            String host = uri.getHost().toLowerCase(Locale.ROOT);
            return HOSTS.contains(host.startsWith("www.") ? host.substring(4) : host);
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
