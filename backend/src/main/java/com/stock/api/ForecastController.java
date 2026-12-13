package com.stock.api;

import com.stock.forecast.ForecastEngine;
import com.stock.service.YahooFinanceClient;
import java.util.Locale;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/quotes")
public class ForecastController {
    private final YahooFinanceClient marketClient;

    public ForecastController(YahooFinanceClient marketClient) {
        this.marketClient = marketClient;
    }

    @GetMapping("/{symbol}/forecast")
    public ResponseEntity<?> forecast(@PathVariable String symbol, @RequestParam(defaultValue = "5") int horizon) {
        String ticker = symbol.trim().toUpperCase(Locale.ROOT);
        if (!ForecastEngine.supports(horizon) || !ticker.matches("(?:[A-Z][A-Z0-9]{0,9}(?:-[A-Z0-9]{1,3})?|[0-9]{4,5}\\.HK)")) {
            return error(HttpStatus.BAD_REQUEST, "Use a US ticker or an HK ticker such as 0700.HK, with a 1, 5 or 20 session horizon.");
        }

        YahooFinanceClient.DailyHistory history;
        try {
            history = marketClient.forecastHistory(ticker);
        } catch (IllegalArgumentException ex) {
            return error(HttpStatus.UNPROCESSABLE_CONTENT, "Forecasts require a US or Hong Kong equity.");
        } catch (IllegalStateException ex) {
            return error(HttpStatus.SERVICE_UNAVAILABLE, "Yahoo Finance history is unavailable for this ticker. Try again later.");
        }

        var closes = history.adjustedCloses();
        if (closes.size() < ForecastEngine.MIN_CLOSES) {
            return error(HttpStatus.UNPROCESSABLE_CONTENT, "At least 190 completed daily closes are required.");
        }
        var result = ForecastEngine.evaluate(closes.stream().mapToDouble(YahooFinanceClient.Point::close).toArray(), horizon);
        double lastClose = history.lastClose();
        return ResponseEntity.ok(new Forecast(ticker, history.currency(), "Yahoo Finance", closes.getLast().date(),
            closes.size(), horizon, lastClose, lastClose * (1 + result.expectedReturn), 100 * result.expectedReturn,
            lastClose * (1 + result.lowerReturn), lastClose * (1 + result.upperReturn),
            result.model, result.scores, result.selectionOrigins, result.holdoutOrigins));
    }

    private static ResponseEntity<Map<String, String>> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }

    public record Forecast(String symbol, String currency, String source, String asOf, int observations, int horizon,
                           double lastClose, double projectedClose, double expectedReturnPercent,
                           double lowerClose, double upperClose, String model, ForecastEngine.Score[] scores,
                           int selectionOrigins, int holdoutOrigins) {}
}
