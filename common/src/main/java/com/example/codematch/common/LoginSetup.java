package com.example.codematch.common;

import org.springframework.security.config.annotation.web.builders.HttpSecurity;

/** Lets one service add an extra way to sign in without the other services knowing about it. */
public interface LoginSetup {
    void apply(HttpSecurity http) throws Exception;
}
