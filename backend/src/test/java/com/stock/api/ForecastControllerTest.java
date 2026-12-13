package com.stock.api;

import com.stock.forecast.ForecastEngine;
import com.stock.service.YahooFinanceClient;
import java.time.LocalDate;
import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ForecastControllerTest {
    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new ForecastController(new YahooFinanceClient() {
        @Override
        public DailyHistory forecastHistory(String symbol) {
            if ("FAIL".equals(symbol)) throw new IllegalStateException("Provider unavailable");
            if ("NEW".equals(symbol)) return new DailyHistory("USD", List.of(), 0);
            String currency = symbol.endsWith(".HK") ? "HKD" : "USD";
            var dates = IntStream.range(0, ForecastEngine.MIN_CLOSES)
                .mapToObj(day -> new Point(LocalDate.of(2025, 1, 1).plusDays(day).toString(), 90))
                .toList();
            return new DailyHistory(currency, dates, 100);
        }
    })).build();

    @Test
    void returnsForecastForUsTickerAndDefaultsToFiveSessions() throws Exception {
        mvc.perform(get("/api/quotes/aapl/forecast"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.symbol").value("AAPL"))
            .andExpect(jsonPath("$.currency").value("USD"))
            .andExpect(jsonPath("$.horizon").value(5))
            .andExpect(jsonPath("$.projectedClose").value(100))
            .andExpect(jsonPath("$.scores[0].model").value("Last close"));
    }

    @Test
    void returnsForecastForHongKongTicker() throws Exception {
        mvc.perform(get("/api/quotes/0700.HK/forecast").param("horizon", "20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.currency").value("HKD"))
            .andExpect(jsonPath("$.horizon").value(20));
    }

    @Test
    void rejectsUnsupportedHorizonAndInsufficientHistory() throws Exception {
        mvc.perform(get("/api/quotes/AAPL/forecast").param("horizon", "10")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/quotes/NEW/forecast")).andExpect(status().is(422)).andExpect(jsonPath("$.error").exists());
    }

    @Test
    void surfacesProviderFailureWithoutForecastingOnFallbackData() throws Exception {
        mvc.perform(get("/api/quotes/FAIL/forecast"))
            .andExpect(status().isServiceUnavailable())
            .andExpect(jsonPath("$.error").exists());
    }
}
