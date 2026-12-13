package com.stock.forecast;

import java.util.Arrays;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ForecastEngineTest {
    @Test
    void flatSeriesSelectsLastCloseAtEveryHorizonWithMinimumHistory() {
        double[] closes = new double[ForecastEngine.MIN_CLOSES];
        Arrays.fill(closes, 100);
        for (int horizon : new int[]{1, 5, 20}) {
            ForecastEngine.Result result = ForecastEngine.evaluate(closes, horizon);
            assertEquals("Last close", result.model);
            assertEquals(0, result.expectedReturn);
            assertEquals(0, result.lowerReturn);
            assertEquals(0, result.upperReturn);
        }
    }

    @Test
    void sustainedTrendBeatsLastCloseOnHoldout() {
        double[] closes = trend();
        ForecastEngine.Result result = ForecastEngine.evaluate(closes, 20);
        assertTrue(!"Last close".equals(result.model));
        assertEquals(Math.expm1(0.02), result.expectedReturn, 1e-12);
        assertTrue(result.lowerReturn <= result.expectedReturn);
        assertTrue(result.upperReturn >= result.expectedReturn);
        assertTrue(result.scores[1].holdoutRmse < result.scores[0].holdoutRmse);
    }

    @Test
    void changesToHoldoutTargetsDoNotAffectModelSelection() {
        double[] closes = trend();
        ForecastEngine.Result original = ForecastEngine.evaluate(closes, 20);
        for (int index = closes.length - original.holdoutOrigins; index < closes.length; index++) {
            closes[index] *= 1.3;
        }
        ForecastEngine.Result changed = ForecastEngine.evaluate(closes, 20);
        assertEquals(original.model, changed.model);
        for (int model = 0; model < original.scores.length; model++) {
            assertEquals(original.scores[model].selectionRmse, changed.scores[model].selectionRmse);
            assertTrue(changed.scores[model].holdoutRmse > original.scores[model].holdoutRmse);
        }
    }

    @Test
    void rejectsInsufficientHistoryInvalidPricesAndUnsupportedHorizons() {
        assertThrows(IllegalArgumentException.class, () -> ForecastEngine.evaluate(new double[189], 20));
        double[] closes = trend();
        assertThrows(IllegalArgumentException.class, () -> ForecastEngine.evaluate(closes, 10));
        closes[0] = Double.NaN;
        assertThrows(IllegalArgumentException.class, () -> ForecastEngine.evaluate(closes, 5));
    }

    private static double[] trend() {
        double[] closes = new double[ForecastEngine.MIN_CLOSES];
        for (int index = 0; index < closes.length; index++) {
            closes[index] = 100 * Math.exp(index * 0.001);
        }
        return closes;
    }
}
