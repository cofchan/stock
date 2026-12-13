package com.stock.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class YahooFinanceClient {
    public record Snapshot(double price, double previousClose, String currency) {
        public double change() { return price - previousClose; }
        public double changePercent() { return previousClose == 0 ? 0 : change() / previousClose * 100; }
    }
    public record Point(String date, double close) {}
    public record Dividend(String exDate, double amount) {}
    public record SearchResult(String symbol, String name, String market) {}

    private final HttpClient httpClient = HttpClient.newBuilder().build();
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final Map<String, CachedResponse> responseCache = new ConcurrentHashMap<>();

    private record CachedResponse(JsonNode value, Instant expiresAt) {}

    public Snapshot snapshot(String symbol) {
        JsonNode meta = request(symbol, "1d", "1d").path("meta");
        double price = number(meta, "regularMarketPrice", 0);
        double previousClose = number(meta, "previousClose", number(meta, "chartPreviousClose", price));
        if (price == 0) throw new IllegalStateException("No live price returned for " + symbol);
        return new Snapshot(price, previousClose, meta.path("currency").asText("USD"));
    }

    public List<Point> history(String symbol, String range) {
        String normalizedRange = range == null ? "1M" : range.toUpperCase();
        String yahooRange = switch (normalizedRange) {
            case "1D" -> "1d";
            case "1M" -> "1mo";
            case "1Y" -> "1y";
            case "2Y" -> "2y";
            case "3Y" -> "3y";
            case "5Y" -> "5y";
            case "10Y" -> "10y";
            default -> "1mo";
        };
        String interval = switch (normalizedRange) {
            case "1D" -> "5m";
            case "1M" -> "1d";
            case "1Y" -> "1wk";
            default -> "1mo";
        };
        boolean intraday = normalizedRange.equals("1D");
        JsonNode result = request(symbol, yahooRange, interval);
        JsonNode timestamps = result.path("timestamp");
        JsonNode closes = result.path("indicators").path("quote").path(0).path("close");
        List<Point> points = new ArrayList<>();
        for (int i = 0; i < timestamps.size() && i < closes.size(); i++) {
            if (!closes.get(i).isNumber()) continue;
            var dateTime = Instant.ofEpochSecond(timestamps.get(i).asLong()).atZone(ZoneOffset.UTC);
            String date = intraday
                ? dateTime.format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                : dateTime.toLocalDate().toString();
            points.add(new Point(date, closes.get(i).asDouble()));
        }
        if (points.isEmpty()) throw new IllegalStateException("Market provider returned no price history for " + symbol);
        return points;
    }

    public record DailyHistory(String currency, List<Point> adjustedCloses, double lastClose) {}

    public DailyHistory forecastHistory(String symbol) {
        JsonNode result = request(symbol, "1y", "1d");
        JsonNode meta = result.path("meta");
        boolean hongKong = symbol.endsWith(".HK");
        String timezone = hongKong ? "Asia/Hong_Kong" : "America/New_York";
        if (!"EQUITY".equals(meta.path("instrumentType").asText())
                || !timezone.equals(meta.path("exchangeTimezoneName").asText())) {
            throw new IllegalArgumentException("Select a US or Hong Kong equity.");
        }

        ZoneId zone = ZoneId.of(timezone);
        LocalDate today = LocalDate.now(zone);
        JsonNode timestamps = result.path("timestamp");
        JsonNode adjusted = result.path("indicators").path("adjclose").path(0).path("adjclose");
        JsonNode closes = result.path("indicators").path("quote").path(0).path("close");
        String currency = meta.path("currency").asText();
        if (currency.isBlank()) throw new IllegalStateException("No market currency returned");
        TreeMap<String, Double> adjustedByDate = new TreeMap<>();
        double lastClose = 0;
        for (int i = 0; i < timestamps.size(); i++) {
            if (!timestamps.path(i).isIntegralNumber()) continue;
            double price = adjusted.path(i).asDouble(0);
            double close = closes.path(i).asDouble(0);
            if (price <= 0 || close <= 0 || !Double.isFinite(price) || !Double.isFinite(close)) continue;
            LocalDate date = Instant.ofEpochSecond(timestamps.path(i).asLong()).atZone(zone).toLocalDate();
            if (!date.isBefore(today)) continue;
            String key = date.toString();
            if (adjustedByDate.isEmpty() || key.compareTo(adjustedByDate.lastKey()) >= 0) lastClose = close;
            adjustedByDate.put(key, price);
        }
        List<Point> points = adjustedByDate.entrySet().stream()
            .map(entry -> new Point(entry.getKey(), entry.getValue())).toList();
        return new DailyHistory(currency, points, lastClose);
    }

    public List<Dividend> dividends(String symbol) {
        JsonNode events = request(symbol, "5y", "1d").path("events").path("dividends");
        List<Dividend> dividends = new ArrayList<>();
        events.properties().forEach(entry -> {
            JsonNode dividend = entry.getValue();
            String date = Instant.ofEpochSecond(dividend.path("date").asLong()).atZone(ZoneOffset.UTC).toLocalDate().toString();
            dividends.add(new Dividend(date, dividend.path("amount").asDouble()));
        });
        return dividends.reversed();
    }

    public List<SearchResult> search(String query) {
        URI uri = URI.create("https://query1.finance.yahoo.com/v1/finance/search?q="
            + URLEncoder.encode(query, StandardCharsets.UTF_8) + "&quotesCount=10&newsCount=0");
        HttpRequest request = HttpRequest.newBuilder(uri).header("User-Agent", "stock-dashboard/1.0").GET().build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) throw new IllegalStateException("Market provider returned HTTP " + response.statusCode());
            JsonNode quotes = objectMapper.readTree(response.body()).path("quotes");
            List<SearchResult> results = new ArrayList<>();
            for (JsonNode quote : quotes) {
                if (!"EQUITY".equalsIgnoreCase(quote.path("quoteType").asText())) continue;
                String symbol = quote.path("symbol").asText();
                String name = quote.path("longname").asText(quote.path("shortname").asText(symbol));
                String exchange = quote.path("exchange").asText();
                String market = exchange.contains("HK") || exchange.contains("Hong") ? "HK" : "US";
                results.add(new SearchResult(symbol, name, market));
            }
            return results;
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to reach market provider", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Market provider request interrupted", ex);
        }
    }

    private JsonNode request(String symbol, String range, String interval) {
        String cacheKey = symbol.toUpperCase() + "|" + range + "|" + interval;
        Instant now = Instant.now();
        CachedResponse cached = responseCache.get(cacheKey);
        if (cached != null && now.isBefore(cached.expiresAt())) return cached.value();
        responseCache.entrySet().removeIf(entry -> !now.isBefore(entry.getValue().expiresAt()));

        String encodedSymbol = URLEncoder.encode(symbol, StandardCharsets.UTF_8).replace("+", "%20");
        URI uri = URI.create("https://query1.finance.yahoo.com/v8/finance/chart/" + encodedSymbol + "?range=" + range + "&interval=" + interval + "&events=div%2Csplits");
        HttpRequest request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(8))
            .header("User-Agent", "stock-dashboard/1.0").GET().build();
        try {
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) throw new IllegalStateException("Market provider returned HTTP " + response.statusCode());
            JsonNode result = objectMapper.readTree(response.body()).path("chart").path("result").path(0);
            if (result.isMissingNode() || result.isNull()) throw new IllegalStateException("Market provider returned no data");
            responseCache.put(cacheKey, new CachedResponse(result, Instant.now().plusSeconds(60)));
            return result;
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to reach market provider", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Market provider request interrupted", ex);
        }
    }

    private static double number(JsonNode node, String field, double fallback) {
        return node.path(field).isNumber() ? node.path(field).asDouble() : fallback;
    }
}
