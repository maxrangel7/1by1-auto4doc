package br.com.onebyone.auto4doc.util;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface SheetColumnName {
    String name() default "";

    String datePattern() default "";

    boolean isChild() default false;
}
