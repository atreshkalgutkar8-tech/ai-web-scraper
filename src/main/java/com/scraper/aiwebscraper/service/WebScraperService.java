package com.scraper.aiwebscraper.service;

import java.io.IOException;
import java.net.Inet4Address;
import java.net.InetAddress;
import java.net.URI;
import java.net.UnknownHostException;
import java.util.Locale;

import org.jsoup.Connection;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

/** Fetches a public web page and returns its title and readable text. */
@Service
public class WebScraperService {

    private static final int CONNECTION_TIMEOUT_MS = 10_000;
    private static final int MAX_DOWNLOAD_BYTES = 2 * 1024 * 1024;
    private static final int MAX_EXTRACTED_TEXT_LENGTH = 100_000;
    private static final String TRUNCATION_MARKER = "\n[Text truncated]";

    /**
     * Downloads and extracts a page. Invalid or non-public URLs are rejected with
     * {@link IllegalArgumentException}; network and HTTP errors are reported as
     * {@link IOException}.
     */
    public ScrapedPage scrape(String webpageUrl) throws IOException {
        URI uri = validateUrl(webpageUrl);

        // Check every resolved address so a hostname with mixed public and private
        // DNS records is rejected rather than allowing Jsoup to choose one at random.
        validatePublicHost(uri.getHost());

        // DNS could theoretically change between validation and the connection.
        // Production deployments should also restrict outbound network access.
        Connection.Response response = Jsoup.connect(uri.toASCIIString())
                .timeout(CONNECTION_TIMEOUT_MS)
                .maxBodySize(MAX_DOWNLOAD_BYTES)
                .followRedirects(false)
                .userAgent("ai-web-scraper/1.0")
                .execute();

        if (response.statusCode() < 200 || response.statusCode() >= 300) {
            throw new IOException("The webpage returned HTTP status " + response.statusCode());
        }

        String contentType = response.contentType();
        if (contentType != null
                && !contentType.toLowerCase(Locale.ROOT).contains("text/html")
                && !contentType.toLowerCase(Locale.ROOT).contains("application/xhtml+xml")) {
            throw new IOException("The URL did not return an HTML page");
        }

        Document document = response.parse();
        document.select("script, style, noscript, nav, footer, header, iframe, svg, canvas")
                .remove();

        String title = document.title().strip();
        String text = document.body() == null ? "" : document.body().text().strip();

        return new ScrapedPage(title, limitText(text));
    }

    private URI validateUrl(String webpageUrl) {
        if (webpageUrl == null || webpageUrl.isBlank()) {
            throw new IllegalArgumentException("A webpage URL is required");
        }

        final URI uri;
        try {
            uri = URI.create(webpageUrl.strip());
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException("The webpage URL is not valid", exception);
        }

        String scheme = uri.getScheme();
        if (scheme == null
                || !(scheme.equalsIgnoreCase("http") || scheme.equalsIgnoreCase("https"))) {
            throw new IllegalArgumentException("Only HTTP and HTTPS URLs are allowed");
        }
        if (uri.getHost() == null || uri.getHost().isBlank() || uri.getRawUserInfo() != null) {
            throw new IllegalArgumentException("The URL must have a valid host and no credentials");
        }

        String host = normalizeHost(uri.getHost());
        if (isLocalHostname(host)) {
            throw new IllegalArgumentException("Local and internal hostnames are not allowed");
        }

        return uri;
    }

    private void validatePublicHost(String host) throws IOException {
        final InetAddress[] addresses;
        try {
            addresses = InetAddress.getAllByName(normalizeHost(host));
        } catch (UnknownHostException exception) {
            throw new IOException("The webpage hostname could not be resolved", exception);
        }

        if (addresses.length == 0) {
            throw new IOException("The webpage hostname did not resolve to an address");
        }

        for (InetAddress address : addresses) {
            if (isNonPublicAddress(address)) {
                throw new IllegalArgumentException("Local and private network addresses are not allowed");
            }
        }
    }

    private boolean isNonPublicAddress(InetAddress address) {
        if (address.isAnyLocalAddress()
                || address.isLoopbackAddress()
                || address.isLinkLocalAddress()
                || address.isSiteLocalAddress()
                || address.isMulticastAddress()) {
            return true;
        }

        byte[] bytes = address.getAddress();
        if (address instanceof Inet4Address) {
            return isNonPublicIpv4(bytes, 0);
        }

        // Reject IPv6 unique-local addresses (fc00::/7), which Java's
        // isSiteLocalAddress does not classify as site-local.
        if ((bytes[0] & 0xfe) == 0xfc) {
            return true;
        }

        // Check IPv4 addresses embedded in common IPv6 transition formats too.
        int embeddedIpv4Offset = embeddedIpv4Offset(bytes);
        return embeddedIpv4Offset >= 0 && isNonPublicIpv4(bytes, embeddedIpv4Offset);
    }

    private boolean isNonPublicIpv4(byte[] bytes, int offset) {
        int first = Byte.toUnsignedInt(bytes[offset]);
        int second = Byte.toUnsignedInt(bytes[offset + 1]);
        int third = Byte.toUnsignedInt(bytes[offset + 2]);

        // Private, loopback, link-local, carrier-grade NAT, documentation,
        // benchmarking, multicast, and reserved IPv4 ranges.
        return first == 0
                || first == 10
                || first == 127
                || first >= 224
                || (first == 100 && second >= 64 && second <= 127)
                || (first == 169 && second == 254)
                || (first == 172 && second >= 16 && second <= 31)
                || (first == 192 && second == 168)
                || (first == 192 && second == 0 && third == 0)
                || (first == 192 && second == 0 && third == 2)
                || (first == 192 && second == 88 && third == 99)
                || (first == 198 && (second == 18 || second == 19))
                || (first == 198 && second == 51 && third == 100)
                || (first == 203 && second == 0 && third == 113);
    }

    private int embeddedIpv4Offset(byte[] ipv6) {
        // IPv4-mapped (::ffff:a.b.c.d), IPv4-compatible (::a.b.c.d), and
        // well-known NAT64 (64:ff9b::a.b.c.d) address formats.
        boolean firstTenBytesAreZero = true;
        for (int index = 0; index < 10; index++) {
            firstTenBytesAreZero &= ipv6[index] == 0;
        }
        if (firstTenBytesAreZero && ipv6[10] == (byte) 0xff && ipv6[11] == (byte) 0xff) {
            return 12;
        }

        boolean firstTwelveBytesAreZero = true;
        for (int index = 0; index < 12; index++) {
            firstTwelveBytesAreZero &= ipv6[index] == 0;
        }
        if (firstTwelveBytesAreZero) {
            return 12;
        }

        if (Byte.toUnsignedInt(ipv6[0]) == 0x00
                && Byte.toUnsignedInt(ipv6[1]) == 0x64
                && Byte.toUnsignedInt(ipv6[2]) == 0xff
                && Byte.toUnsignedInt(ipv6[3]) == 0x9b) {
            return 12;
        }

        // 6to4 addresses encode their IPv4 endpoint in bytes 2 through 5.
        if (Byte.toUnsignedInt(ipv6[0]) == 0x20 && Byte.toUnsignedInt(ipv6[1]) == 0x02) {
            return 2;
        }

        return -1;
    }

    private boolean isLocalHostname(String host) {
        return host.equals("localhost")
                || host.endsWith(".localhost")
                || host.endsWith(".local")
                || host.endsWith(".internal")
                || host.endsWith(".test")
                || host.endsWith(".invalid")
                || host.endsWith(".example");
    }

    private String normalizeHost(String host) {
        String normalized = host;
        if (normalized.startsWith("[") && normalized.endsWith("]")) {
            normalized = normalized.substring(1, normalized.length() - 1);
        }
        if (normalized.endsWith(".")) {
            normalized = normalized.substring(0, normalized.length() - 1);
        }
        return normalized.toLowerCase(Locale.ROOT);
    }

    private String limitText(String text) {
        if (text.length() <= MAX_EXTRACTED_TEXT_LENGTH) {
            return text;
        }

        int contentLimit = MAX_EXTRACTED_TEXT_LENGTH - TRUNCATION_MARKER.length();
        // Avoid splitting a UTF-16 surrogate pair at the truncation boundary.
        if (contentLimit > 0 && Character.isHighSurrogate(text.charAt(contentLimit - 1))) {
            contentLimit--;
        }
        return text.substring(0, contentLimit).stripTrailing() + TRUNCATION_MARKER;
    }

    /** The extracted page title and readable body text. */
    public record ScrapedPage(String title, String text) {
    }
}
