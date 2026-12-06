package com.shopverse.common;

import com.shopverse.common.error.GlobalExceptionHandler;
import com.shopverse.common.web.RequestIdFilter;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Import;

// An AUTO-configuration: Spring Boot finds it through the file
// META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
// Any service that has "common" on its classpath gets these two beans, with no @ComponentScan and no code.
// (This is exactly how Spring Boot's own starters work.)
@AutoConfiguration
@ConditionalOnWebApplication           // only in web apps
@Import({RequestIdFilter.class, GlobalExceptionHandler.class})
public class CommonWebAutoConfiguration {
}