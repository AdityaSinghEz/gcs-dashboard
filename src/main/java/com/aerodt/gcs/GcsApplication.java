package com.aerodt.gcs;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import javafx.stage.Stage;

import java.util.List;

public class GcsApplication extends Application {

    private final XYChart.Series<Number, Number> egtSeries = new XYChart.Series<>();
    private final XYChart.Series<Number, Number> chtSeries = new XYChart.Series<>();

    @Override
    public void start(Stage stage) {
        NumberAxis xAxis = new NumberAxis();
        xAxis.setLabel("Time (s)");
        NumberAxis yAxis = new NumberAxis();
        yAxis.setLabel("Temperature (C)");

        LineChart<Number, Number> chart = new LineChart<>(xAxis, yAxis);
        chart.setTitle("Engine Temperatures");
        egtSeries.setName("EGT");
        chtSeries.setName("CHT");
        chart.getData().add(egtSeries);
        chart.getData().add(chtSeries);

        chart.setAnimated(false);
        chart.setCreateSymbols(false);

        Scene scene = new Scene(chart, 800, 500);
        stage.setResizable(true);
        stage.setWidth(1000);
        stage.setHeight(650);
        stage.setTitle("Aero Engine DT - Ground Control Station");
        stage.setScene(scene);
        stage.show();

        TelemetryClient client = new TelemetryClient("http://192.168.31.207:8000");

        new Thread(() -> {
            try {
                TelemetryResult result = client.fetchTelemetry("runone", "egt_c,cht_c", 0, 100, 1000);

                Platform.runLater(() -> {
                    List<Double> time = result.time();
                    List<Double> egt = result.channels().get("egt_c");
                    List<Double> cht = result.channels().get("cht_c");

                    for (int i = 0; i < time.size(); i++) {
                        egtSeries.getData().add(new XYChart.Data<>(time.get(i), egt.get(i)));
                        chtSeries.getData().add(new XYChart.Data<>(time.get(i), cht.get(i)));
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}