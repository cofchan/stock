package com.stock.forecast;

import java.util.Arrays;

public final class ForecastEngine {
    public static final int MIN_CLOSES = 190;
    private static final int TRAINING_RETURNS = 60;
    private static final int SELECTION_ORIGINS = 50;
    private static final int HOLDOUT_ORIGINS = 40;
    private static final String[] MODELS = {
        "Last close", "60-session drift", "Regularized AR(1)", "Drift + AR ensemble"
    };

    private ForecastEngine() {}

    public static boolean supports(int horizon) {
        return horizon == 1 || horizon == 5 || horizon == 20;
    }

    public static Result evaluate(double[] closes, int horizon) {
        if (closes.length < MIN_CLOSES || !supports(horizon)) {
            throw new IllegalArgumentException("Forecast requires 190 closes and a 1, 5 or 20 session horizon.");
        }
        double[] logPrices = new double[closes.length];
        for (int i = 0; i < closes.length; i++) {
            if (!Double.isFinite(closes[i]) || closes[i] <= 0) {
                throw new IllegalArgumentException("Forecast prices must be positive and finite.");
            }
            logPrices[i] = Math.log(closes[i]);
        }

        int holdoutStart = closes.length - horizon - HOLDOUT_ORIGINS;
        int selectionEnd = holdoutStart - horizon;
        double[] selectionErrors = new double[MODELS.length];
        double[] holdoutErrors = new double[MODELS.length];
        double[][] residuals = new double[MODELS.length][HOLDOUT_ORIGINS];
        for (int origin = selectionEnd - SELECTION_ORIGINS + 1; origin <= selectionEnd; origin++) {
            accumulate(logPrices, origin, horizon, selectionErrors, null, 0);
        }
        int winner = 0;
        for (int model = 1; model < MODELS.length; model++) {
            if (selectionErrors[model] < selectionErrors[winner]) winner = model;
        }
        for (int origin = holdoutStart; origin < holdoutStart + HOLDOUT_ORIGINS; origin++) {
            accumulate(logPrices, origin, horizon, holdoutErrors, residuals, origin - holdoutStart);
        }

        double[] errors = residuals[winner];
        Arrays.sort(errors);
        double[] forecasts = predict(logPrices, closes.length - 1, horizon);
        double forecast = forecasts[winner];
        Score[] scores = new Score[MODELS.length];
        for (int model = 0; model < MODELS.length; model++) {
            scores[model] = new Score(MODELS[model], rmse(selectionErrors[model], SELECTION_ORIGINS),
                rmse(holdoutErrors[model], HOLDOUT_ORIGINS));
        }
        // Keep the point estimate inside the empirical range even when residuals are biased.
        return new Result(MODELS[winner], Math.expm1(forecast),
            Math.expm1(forecast + Math.min(0, errors[3])),
            Math.expm1(forecast + Math.max(0, errors[36])),
            scores, SELECTION_ORIGINS, HOLDOUT_ORIGINS);
    }

    private static void accumulate(double[] prices, int origin, int horizon, double[] squaredErrors,
                                   double[][] residuals, int row) {
        double actual = prices[origin + horizon] - prices[origin];
        double[] forecasts = predict(prices, origin, horizon);
        for (int model = 0; model < forecasts.length; model++) {
            double error = actual - forecasts[model];
            squaredErrors[model] += error * error;
            if (residuals != null) residuals[model][row] = error;
        }
    }

    private static double[] predict(double[] prices, int origin, int horizon) {
        int start = origin - TRAINING_RETURNS;
        double mean = (prices[origin] - prices[start]) / TRAINING_RETURNS;
        double covariance = 0;
        double variance = 0;
        for (int i = start + 2; i <= origin; i++) {
            double previous = prices[i - 1] - prices[i - 2] - mean;
            double current = prices[i] - prices[i - 1] - mean;
            covariance += previous * current;
            variance += previous * previous;
        }
        double coefficient = Math.max(-0.95, Math.min(0.95, covariance / (1.25 * variance + 1e-12)));
        double drift = mean * horizon;
        double deviation = prices[origin] - prices[origin - 1] - mean;
        double autoregression = drift;
        for (int step = 0; step < horizon; step++) {
            deviation *= coefficient;
            autoregression += deviation;
        }
        return new double[]{0, drift, autoregression, (drift + autoregression) / 2};
    }

    private static double rmse(double squaredError, int count) {
        return Math.sqrt(squaredError / count) * 100;
    }

    public static final class Result {
        public final String model;
        public final double expectedReturn;
        public final double lowerReturn;
        public final double upperReturn;
        public final Score[] scores;
        public final int selectionOrigins;
        public final int holdoutOrigins;

        private Result(String model, double expectedReturn, double lowerReturn, double upperReturn,
                       Score[] scores, int selectionOrigins, int holdoutOrigins) {
            this.model = model;
            this.expectedReturn = expectedReturn;
            this.lowerReturn = lowerReturn;
            this.upperReturn = upperReturn;
            this.scores = scores;
            this.selectionOrigins = selectionOrigins;
            this.holdoutOrigins = holdoutOrigins;
        }
    }

    public static final class Score {
        public final String model;
        public final double selectionRmse;
        public final double holdoutRmse;

        private Score(String model, double selectionRmse, double holdoutRmse) {
            this.model = model;
            this.selectionRmse = selectionRmse;
            this.holdoutRmse = holdoutRmse;
        }
    }
}
