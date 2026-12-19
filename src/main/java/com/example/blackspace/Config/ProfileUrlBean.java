package com.example.blackspace.Config;

import org.springframework.stereotype.Component;

/**
 * Spring bean to expose ProfileUrlUtil methods to Thymeleaf templates.
 * Usage in templates: ${@profileUrlBean.encode(username)}
 */
@Component("profileUrlBean")
public class ProfileUrlBean {

    public String encode(String username) {
        return ProfileUrlUtil.encode(username);
    }

    public String decode(String encoded) {
        return ProfileUrlUtil.decode(encoded);
    }
}
