package it.stelvio.dpf;

import java.net.URI;
import java.time.Instant;
import java.time.ZoneId;

/** Local, optional support reminders. A visit to PayPal is not evidence of payment. */
final class DonationPolicy {
    private static final long WEEK = 7L * 24 * 60 * 60 * 1000;
    static boolean due(long now, long since, long lastShown, long confirmed, boolean disabled) {
        if (disabled || since <= 0 || now < since || now < lastShown || now < confirmed) return false;
        long base = Math.max(since, Math.max(lastShown, confirmed));
        if (confirmed <= 0) return now - base >= WEEK;
        long next = Instant.ofEpochMilli(base).atZone(ZoneId.systemDefault()).plusMonths(3).toInstant().toEpochMilli();
        return now >= next;
    }
    static boolean validLink(String raw) {
        try {
            URI uri = URI.create(raw.trim());
            String host = uri.getHost(), path = uri.getPath();
            if (!"https".equalsIgnoreCase(uri.getScheme()) || host == null || uri.getRawUserInfo() != null || uri.getPort() != -1 || path == null) return false;
            if (host.equalsIgnoreCase("paypal.me") || host.equalsIgnoreCase("www.paypal.me")) return path.matches("/[A-Za-z0-9._-]+/?");
            if (!host.equalsIgnoreCase("paypal.com") && !host.equalsIgnoreCase("www.paypal.com")) return false;
            return path.matches("/donate/?") && uri.getRawQuery() != null && uri.getRawQuery().matches("(?:[^&]+&)*hosted_button_id=[A-Za-z0-9_-]+(?:&[^&]+)*")
                || path.matches("/paypalme/[A-Za-z0-9._-]+/?");
        } catch (Exception ex) { return false; }
    }
}
