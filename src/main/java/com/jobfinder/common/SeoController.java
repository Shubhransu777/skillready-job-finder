package com.jobfinder.common;

import com.jobfinder.common.Enums.JobStatus;
import com.jobfinder.config.AppProperties;
import com.jobfinder.job.JobPosting;
import com.jobfinder.job.JobPostingRepository;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class SeoController {

    private static final DateTimeFormatter ISO_DATE = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    private final JobPostingRepository jobRepository;
    private final AppProperties appProperties;

    public SeoController(JobPostingRepository jobRepository, AppProperties appProperties) {
        this.jobRepository = jobRepository;
        this.appProperties = appProperties;
    }

    @GetMapping(value = "/robots.txt", produces = MediaType.TEXT_PLAIN_VALUE)
    public String robotsTxt() {
        String baseUrl = trimTrailingSlash(appProperties.baseUrl());
        return """
                User-agent: *
                Allow: /
                Allow: /jobs
                Disallow: /dashboard
                Disallow: /profile
                Disallow: /mock
                Disallow: /recruiter
                Disallow: /admin
                Disallow: /internal
                Disallow: /alerts/unsubscribe

                Sitemap: %s/sitemap.xml
                """.formatted(baseUrl);
    }

    @GetMapping(value = "/sitemap.xml", produces = MediaType.APPLICATION_XML_VALUE)
    public String sitemapXml() {
        String baseUrl = trimTrailingSlash(appProperties.baseUrl());
        List<JobPosting> jobs = jobRepository.findByStatusOrderByPublishedAtDesc(JobStatus.PUBLISHED);

        StringBuilder xml = new StringBuilder();
        xml.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n");
        xml.append("<urlset xmlns=\"http://www.sitemaps.org/schemas/sitemap/0.9\">\n");
        appendUrl(xml, baseUrl + "/", "daily", "1.0", null);
        appendUrl(xml, baseUrl + "/jobs", "daily", "0.9", null);
        appendUrl(xml, baseUrl + "/jobs?sector=GOVERNMENT", "daily", "0.8", null);
        appendUrl(xml, baseUrl + "/jobs?sector=PRIVATE", "daily", "0.8", null);
        for (JobPosting job : jobs) {
            String lastMod = job.getUpdatedAt() != null ? ISO_DATE.format(job.getUpdatedAt()) : null;
            appendUrl(xml, baseUrl + "/jobs/" + job.getId(), "weekly", "0.7", lastMod);
        }
        xml.append("</urlset>\n");
        return xml.toString();
    }

    private void appendUrl(StringBuilder xml, String loc, String changeFreq, String priority, String lastMod) {
        xml.append("  <url>\n");
        xml.append("    <loc>").append(escapeXml(loc)).append("</loc>\n");
        if (lastMod != null) {
            xml.append("    <lastmod>").append(lastMod).append("</lastmod>\n");
        }
        xml.append("    <changefreq>").append(changeFreq).append("</changefreq>\n");
        xml.append("    <priority>").append(priority).append("</priority>\n");
        xml.append("  </url>\n");
    }

    private String trimTrailingSlash(String url) {
        if (url == null || url.isBlank()) return "https://skillready-job-finder.vercel.app";
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private String escapeXml(String s) {
        return s.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
