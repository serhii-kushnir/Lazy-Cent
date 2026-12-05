package org.lazycent.config;

import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.LocaleResolver;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.InterceptorRegistration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.i18n.LocaleChangeInterceptor;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;

import java.util.Locale;
import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class WebConfigTest {

    private final WebConfig config = new WebConfig();

    @Test
    void localeResolver_isNotNull() {
        assertThat(config.localeResolver()).isNotNull();
    }

    @Test
    void localeResolver_defaultsToUkrainian_whenNoSessionAndNoAcceptLanguage() {
        LocaleResolver resolver = config.localeResolver();
        MockHttpServletRequest request = new MockHttpServletRequest();
        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.forLanguageTag("uk-UA"));
    }

    @Test
    void localeResolver_ignoresAcceptLanguage_andFallsBackToUkrainian() {
        LocaleResolver resolver = config.localeResolver();
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Accept-Language", "en-US,en;q=0.9");
        assertThat(resolver.resolveLocale(request))
                .as("Мова браузера ігнорується, fallback — українська")
                .isEqualTo(Locale.forLanguageTag("uk-UA"));
    }

    @Test
    void localeResolver_usesSessionLocale_whenSet() {
        LocaleResolver resolver = config.localeResolver();
        MockHttpServletRequest request = new MockHttpServletRequest();
        Objects.requireNonNull(request.getSession())
                .setAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME, Locale.ENGLISH);
        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.ENGLISH);
    }

    @Test
    void localeResolver_setsLocaleWithoutResponse() {
        LocaleResolver resolver = config.localeResolver();
        MockHttpServletRequest request = new MockHttpServletRequest();

        resolver.setLocale(request, null, Locale.ENGLISH);

        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.ENGLISH);
    }

    @Test
    void localeResolver_clearsLocale_whenLocaleIsNull() {
        LocaleResolver resolver = config.localeResolver();
        MockHttpServletRequest request = new MockHttpServletRequest();
        Objects.requireNonNull(request.getSession())
                .setAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME, Locale.ENGLISH);
        MockHttpServletResponse response = new MockHttpServletResponse();

        resolver.setLocale(request, response, null);

        assertThat(request.getSession().getAttribute(SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME)).isNull();
        assertThat(Objects.requireNonNull(response.getCookie("LAZYCENT_LANG")).getMaxAge()).isZero();
        assertThat(resolver.resolveLocale(request)).isEqualTo(Locale.forLanguageTag("uk-UA"));
        assertThat(LocaleContextHolder.getLocale()).isNotEqualTo(Locale.ENGLISH);
        LocaleContextHolder.resetLocaleContext();
    }

    @Test
    void localeChangeInterceptor_paramNameIsLang() {
        LocaleChangeInterceptor interceptor = config.localeChangeInterceptor();
        assertThat(interceptor.getParamName()).isEqualTo("lang");
    }

    @Test
    void addInterceptors_registersLocaleChangeInterceptor() {
        InterceptorRegistry registry = mock(InterceptorRegistry.class);
        InterceptorRegistration registration = mock(InterceptorRegistration.class);
        when(registry.addInterceptor(any(HandlerInterceptor.class))).thenReturn(registration);
        when(registration.addPathPatterns(any(String[].class))).thenReturn(registration);

        config.addInterceptors(registry);

        verify(registry).addInterceptor(any(LocaleChangeInterceptor.class));
        verify(registration).addPathPatterns(
                "/", "/login", "/register",
                "/privacy", "/terms", "/about", "/contact", "/editorial-policy",
                "/family-expenses", "/budget-planning", "/income-tracker",
                "/forgot-password", "/reset-password");
    }

    @Test
    void addResourceHandlers_registersWebjarsPath() {
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class, Mockito.RETURNS_DEEP_STUBS);
        config.addResourceHandlers(registry);
        verify(registry).addResourceHandler("/webjars/**");
    }

    @Test
    void addResourceHandlers_doesNotThrow() {
        ResourceHandlerRegistry registry = mock(ResourceHandlerRegistry.class, Mockito.RETURNS_DEEP_STUBS);
        assertThatCode(() -> config.addResourceHandlers(registry)).doesNotThrowAnyException();
    }
}