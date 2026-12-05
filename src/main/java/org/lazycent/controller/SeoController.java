package org.lazycent.controller;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SeoController {

    @SuppressWarnings("HttpUrlsUsage")
    private static final String SITEMAP_NAMESPACE = "http://www.sitemaps.org/schemas/sitemap/0.9";

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String getRobotsTxt() {
        return """
                User-agent: *
                Allow: /
                Allow: /login
                Allow: /register
                Allow: /privacy
                Allow: /terms
                Allow: /family-expenses
                Allow: /budget-planning
                Allow: /income-tracker
                Disallow: /home
                Disallow: /budget
                Disallow: /totals
                Disallow: /all-days
                Disallow: /notes
                Disallow: /settings
                Disallow: /day/

                Sitemap: https://lazycent.com/sitemap.xml""".stripTrailing();
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String getSitemapXml() {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <urlset xmlns="%s">
                  <url>
                    <loc>https://lazycent.com/</loc>
                    <lastmod>2026-10-22</lastmod>
                    <changefreq>weekly</changefreq>
                    <priority>1.0</priority>
                  </url>
                  <url>
                    <loc>https://lazycent.com/family-expenses</loc>
                    <lastmod>2026-11-27</lastmod>
                    <changefreq>monthly</changefreq>
                    <priority>0.8</priority>
                  </url>
                  <url>
                    <loc>https://lazycent.com/family-expenses?lang=en</loc>
                    <lastmod>2026-11-27</lastmod>
                    <changefreq>monthly</changefreq>
                    <priority>0.8</priority>
                  </url>
                  <url>
                    <loc>https://lazycent.com/budget-planning</loc>
                    <lastmod>2026-11-27</lastmod>
                    <changefreq>monthly</changefreq>
                    <priority>0.8</priority>
                  </url>
                  <url>
                    <loc>https://lazycent.com/budget-planning?lang=en</loc>
                    <lastmod>2026-11-27</lastmod>
                    <changefreq>monthly</changefreq>
                    <priority>0.8</priority>
                  </url>
                  <url>
                    <loc>https://lazycent.com/income-tracker</loc>
                    <lastmod>2026-11-27</lastmod>
                    <changefreq>monthly</changefreq>
                    <priority>0.8</priority>
                  </url>
                  <url>
                    <loc>https://lazycent.com/income-tracker?lang=en</loc>
                    <lastmod>2026-11-27</lastmod>
                    <changefreq>monthly</changefreq>
                    <priority>0.8</priority>
                  </url>
                  <url>
                    <loc>https://lazycent.com/login</loc>
                    <changefreq>monthly</changefreq>
                    <priority>0.8</priority>
                  </url>
                  <url>
                    <loc>https://lazycent.com/register</loc>
                    <changefreq>monthly</changefreq>
                    <priority>0.8</priority>
                  </url>
                  <url>
                    <loc>https://lazycent.com/privacy</loc>
                    <changefreq>yearly</changefreq>
                    <priority>0.5</priority>
                  </url>
                  <url>
                    <loc>https://lazycent.com/terms</loc>
                    <changefreq>yearly</changefreq>
                    <priority>0.5</priority>
                  </url>
                </urlset>""".formatted(SITEMAP_NAMESPACE).stripTrailing();
    }
}