package org.lazycent.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.MessageSource;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.Locale;
import java.util.List;
import java.util.Map;

@Controller
public class PageController {

    private final MessageSource messageSource;
    private final ObjectMapper objectMapper;

    public PageController(MessageSource messageSource, ObjectMapper objectMapper) {
        this.messageSource = messageSource;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/")
    public String index(Model model) throws JsonProcessingException {
        Locale locale = LocaleContextHolder.getLocale();
        boolean english = "en".equals(locale.getLanguage());
        Map<String, Object> structuredData = Map.of(
                "@context", "https://schema.org",
                "@graph", List.of(
                        Map.of(
                                "@type", "WebSite",
                                "@id", "https://lazycent.com/#website",
                                "url", "https://lazycent.com/",
                                "name", "Lazy Cent",
                                "inLanguage", List.of("uk", "en")),
                        Map.ofEntries(
                                Map.entry("@type", "SoftwareApplication"),
                                Map.entry("@id", "https://lazycent.com/#app"),
                                Map.entry("name", "Lazy Cent"),
                                Map.entry("url", "https://lazycent.com/"),
                                Map.entry("description", messageSource.getMessage("landing.meta.description", null, locale)),
                                Map.entry("inLanguage", locale.getLanguage()),
                                Map.entry("operatingSystem", "Web"),
                                Map.entry("applicationCategory", "FinanceApplication"),
                                Map.entry("image", english
                                        ? "https://lazycent.com/img/og-en.png"
                                        : "https://lazycent.com/img/og-uk.png"),
                                Map.entry("screenshot", List.of(
                                        "https://lazycent.com/img/lazycent/ua/budget_ua.png",
                                        "https://lazycent.com/img/lazycent/ua/totals_ua.png",
                                        "https://lazycent.com/img/lazycent/ua/all-days_ua.png")),
                                Map.entry("datePublished", "2026-01-15"),
                                Map.entry("dateModified", "2026-11-26"),
                                Map.entry("offers", Map.of(
                                        "@type", "Offer",
                                        "price", "0",
                                        "priceCurrency", "UAH")),
                                Map.entry("author", Map.of("@id", "https://lazycent.com/#author"))),
                        Map.of(
                                "@type", "Person",
                                "@id", "https://lazycent.com/#author",
                                "name", "Serhii Kushnir",
                                "url", "https://lazycent.com/about")));
        String structuredDataJson = objectMapper.writeValueAsString(structuredData)
                .replace("<", "\\u003c");
        model.addAttribute("structuredData", structuredDataJson);
        return "index";
    }

    @GetMapping("/privacy")
    public String privacy() {
        return localizedPage("privacy");
    }

    @GetMapping("/terms")
    public String terms() {
        return localizedPage("terms");
    }

    /**
     * Вибирає шаблон за локаллю:
     * - uk → privacy.html / terms.html
     * - en → privacy_en.html / terms_en.html
     */
    private String localizedPage(String baseName) {
        Locale locale = LocaleContextHolder.getLocale();
        if ("en".equals(locale.getLanguage())) {
            return baseName + "_en";
        }
        return baseName;
    }

    @GetMapping("/about")
    public String about() {
        return "about"; // створіть шаблон about.html за зразком privacy.html
    }

    @GetMapping("/contact")
    public String contact() {
        return "contact";
    }

    @GetMapping("/editorial-policy")
    public String editorialPolicy() {
        return "editorial-policy";
    }

    @GetMapping("/family-expenses")
    public String familyExpenses(Model model) throws JsonProcessingException {
        return seoTopic(model, "family-expenses", "seo.familyExpenses");
    }

    @GetMapping("/budget-planning")
    public String budgetPlanning(Model model) throws JsonProcessingException {
        return seoTopic(model, "budget-planning", "seo.budgetPlanning");
    }

    @GetMapping("/income-tracker")
    public String incomeTracker(Model model) throws JsonProcessingException {
        return seoTopic(model, "income-tracker", "seo.incomeTracker");
    }

    private String seoTopic(Model model, String slug, String messagePrefix) throws JsonProcessingException {
        Locale locale = LocaleContextHolder.getLocale();
        boolean english = "en".equals(locale.getLanguage());
        String canonicalUrl = "https://lazycent.com/" + slug + (english ? "?lang=en" : "");
        Map<String, Object> structuredData = Map.of(
                "@context", "https://schema.org",
                "@type", "WebPage",
                "name", message(messagePrefix + ".title", locale),
                "description", message(messagePrefix + ".description", locale),
                "url", canonicalUrl,
                "inLanguage", locale.getLanguage(),
                "isPartOf", Map.of(
                        "@type", "WebSite",
                        "name", "Lazy Cent",
                        "url", "https://lazycent.com/"));

        model.addAttribute("seoTitle", message(messagePrefix + ".title", locale));
        model.addAttribute("seoDescription", message(messagePrefix + ".description", locale));
        model.addAttribute("seoStructuredData", objectMapper.writeValueAsString(structuredData)
                .replace("<", "\\u003c"));
        model.addAttribute("seoHeading", message(messagePrefix + ".heading", locale));
        model.addAttribute("seoIntro", message(messagePrefix + ".intro", locale));
        model.addAttribute("seoStepsHeading", message(messagePrefix + ".stepsHeading", locale));
        model.addAttribute("seoSteps", List.of(
                message(messagePrefix + ".step1", locale),
                message(messagePrefix + ".step2", locale),
                message(messagePrefix + ".step3", locale)));
        model.addAttribute("seoSections", List.of(
                new SeoSection(message(messagePrefix + ".section1.title", locale),
                        message(messagePrefix + ".section1.body", locale)),
                new SeoSection(message(messagePrefix + ".section2.title", locale),
                        message(messagePrefix + ".section2.body", locale)),
                new SeoSection(message(messagePrefix + ".section3.title", locale),
                        message(messagePrefix + ".section3.body", locale))));
        model.addAttribute("seoFaqHeading", message(messagePrefix + ".faqHeading", locale));
        model.addAttribute("seoFaqs", List.of(
                new SeoFaq(message(messagePrefix + ".faq1.question", locale),
                        message(messagePrefix + ".faq1.answer", locale)),
                new SeoFaq(message(messagePrefix + ".faq2.question", locale),
                        message(messagePrefix + ".faq2.answer", locale)),
                new SeoFaq(message(messagePrefix + ".faq3.question", locale),
                        message(messagePrefix + ".faq3.answer", locale))));
        model.addAttribute("seoCanonicalUrl", canonicalUrl);
        model.addAttribute("seoEnglish", english);
        model.addAttribute("seoSlug", slug);
        return "seo-topic";
    }

    private String message(String key, Locale locale) {
        return messageSource.getMessage(key, null, locale);
    }

    public record SeoSection(String title, String body) {}

    public record SeoFaq(String question, String answer) {}
}