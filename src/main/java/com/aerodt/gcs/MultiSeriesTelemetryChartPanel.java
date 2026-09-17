package com.aerodt.gcs;

import javafx.application.Platform;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class MultiSeriesTelemetryChartPanel {

    private final LineChart<Number, Number> chart;
    private final Map<String, XYChart.Series<Number, Number>> seriesByChannel = new LinkedHashMap<>();

    private Consumer<String> onError = msg -> {
    };

    public MultiSeriesTelemetryChartPanel(String title, String yAxisLabel,
            String[] channelKeys, String[] seriesLabels) {
        if (channelKeys.length != seriesLabels.length) {
            throw new IllegalArgumentException(
                    "channelKeys (" + channelKeys.length + ") and seriesLabels (" + seriesLabels.length
                            + ") must be the same length for chart '" + title + "'");
        }

        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Time (s)");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel(yAxisLabel);

        chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle(title);
        chart.setAnimated(false);
        chart.setCreateSymbols(false);
        chart.setLegendVisible(true);

        for (int i = 0; i < channelKeys.length; i++) {
            XYChart.Series<Number, Number> series = new XYChart.Series<>();
            series.setName(seriesLabels[i]);
            chart.getData().add(series);
            seriesByChannel.put(channelKeys[i], series);
        }
    }

    public LineChart<Number, Number> getChart() {
        return chart;
    }

    public void setOnError(Consumer<String> onError) {
        this.onError = onError;
    }

    public void updateData(TelemetryResult result) {
        if (result == null) {
            Platform.runLater(
                    () -> onError.accept("updateData() was called with a null result - this is a bug in the caller."));
            return;
        }

        List<Double> time = result.time();

        Platform.runLater(() -> {
            for (Map.Entry<String, XYChart.Series<Number, Number>> entry : seriesByChannel.entrySet()) {
                String channelKey = entry.getKey();
                XYChart.Series<Number, Number> series = entry.getValue();

                try {
                    List<Double> values = result.channels().get(channelKey);
                    series.getData().clear();

                    if (values == null) {
                        onError.accept("No data for '" + channelKey + "'");
                        continue;
                    }

                    int count = Math.min(time.size(), values.size());
                    for (int i = 0; i < count; i++) {
                        series.getData().add(new XYChart.Data<>(time.get(i), values.get(i)));
                    }
                } catch (Exception e) {
                    onError.accept("Failed to render '" + channelKey + "': " + e.getMessage());
                }
            }
        });
    }
}