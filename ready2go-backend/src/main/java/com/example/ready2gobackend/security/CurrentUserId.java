package com.example.ready2gobackend.security;

// Put on a controller parameter (Long userId) to receive the id of the logged-in user.
// Today it is read from the X-User-Id header; when JWT arrives only CurrentUserIdResolver changes.

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.PARAMETER)
@Retention(RetentionPolicy.RUNTIME)
public @interface CurrentUserId {
}
