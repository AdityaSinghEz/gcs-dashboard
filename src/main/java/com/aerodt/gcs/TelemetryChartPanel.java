package com.aerodt.gcs;

import javafx.application.Platform;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

import java.util.List;
import java.util.function.Consumer;

public class TelemetryChartPanel {

    private final LineChart<Number, Number> chart;
    private final XYChart.Series<Number, Number> series = new XYChart.Series<>();
    private final String channelKey;
    private final String baseTitle;

    private Consumer<String> onError = msg -> { };
    private boolean errorShownOnTitle = false;

    public TelemetryChartPanel(String title, String yAxisLabel, String channelKey) {
        this.channelKey = channelKey;
        this.baseTitle = title;

        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Time (s)");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(yAxisLabel);

        chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(false);

        series.setName(title);
        chart.getData().add(series);
    }

    public LineChart<Number, Number> getChart() {
        return chart;
    }

    public void setOnError(Consumer<String> onError) {
        this.onError = onError;
    }

    public void updateData(TelemetryResult result) {
        if (result == null) {
            reportError("updateData() was called with a null result - this is a bug in the caller.");
            return;
        }

        List<Double> time = result.time();
        List<Double> values = result.channels().get(channelKey);

        if (values == null) {
            reportError("No data for '" + channelKey + "'. Available channels: " + result.channels().keySet());
            markTitleAsError(true);
            return;
        }

        markTitleAsError(false);

        int count = Math.min(time.size(), values.size());
        boolean mismatched = values.size() != time.size();

        Platform.runLater(() -> {
            try {
                series.getData().clear();
                for (int i = 0; i < count; i++) {
                    series.getData().add(new XYChart.Data<>(time.get(i), values.get(i)));
                }
                if (mismatched) {
                    reportError("'" + channelKey + "' had a length mismatch (time=" + time.size()
                            + ", values=" + values.size() + ") - data was truncated.");
                }
            } catch (Exception e) {
                reportError("Failed to render chart for '" + channelKey + "': " + e.getMessage());
            }
        });
    }

    private void markTitleAsError(boolean isError) {
        Platform.runLater(() -> {
            if (isError && !errorShownOnTitle) {
                chart.setTitle(baseTitle + " - NO DATA");
                errorShownOnTitle = true;
            } else if (!isError && errorShownOnTitle) {
                chart.setTitle(baseTitle);
                errorShownOnTitle = false;
            }
        });
    }

    private void reportError(String message) {
        Platform.runLater(() -> onError.accept(message));
    }
}