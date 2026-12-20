package com.movie.global.aop;

import java.lang.annotation.*;

/** Records a successful administrative mutation. The optional argument is an ID, never a DTO. */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Audited {
    String action();

    String entityType();

    int projectArgument() default -1;

    int idArgument() default -1;
}
