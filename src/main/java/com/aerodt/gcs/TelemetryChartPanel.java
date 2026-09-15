package com.aerodt.gcs;

import javafx.application.Platform;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;

import java.util.List;
public class TelemetryChartPanel {

    private final LineChart<Number, Number> chart;
    private final XYChart.Series<Number, Number> series = new XYChart.Series<>();
    private final String channelKey;

    /**
     * @param title      chart title, e.g. "Engine EGT"
     * @param yAxisLabel y-axis label, e.g. "EGT (C)"
     * @param channelKey the backend channel name this chart displays, e.g. "egt_c"
     */
    public TelemetryChartPanel(String title, String yAxisLabel, String channelKey) {
        this.channelKey = channelKey;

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
    public void updateData(TelemetryResult result) {
        List<Double> time = result.time();
        List<Double> values = result.channels().get(channelKey);

        if (values == null) {
            System.err.println("No data for channel: " + channelKey);
            return;
        }

        Platform.runLater(() -> {
            series.getData().clear();
            for (int i = 0; i < time.size(); i++) {
                series.getData().add(new XYChart.Data<>(time.get(i), values.get(i)));
            }
        });
    }
}