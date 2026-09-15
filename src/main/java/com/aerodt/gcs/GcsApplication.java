package com.aerodt.gcs;

import javafx.application.Application;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;

public class GcsApplication extends Application {

    private final TelemetryClient client = new TelemetryClient("http://192.168.31.207:8000");
    private final String runId = "c0e4a136-f767-4537-b983-edc0aa9d07ff";

    @Override
    public void start(Stage stage) {
        TelemetryChartPanel egtPanel = new TelemetryChartPanel("Engine EGT", "EGT (C)", "egt_c");
        TelemetryChartPanel chtPanel = new TelemetryChartPanel("Engine CHT", "CHT (C)", "cht_c");
        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));
        grid.add(egtPanel.getChart(), 0, 0);
        grid.add(chtPanel.getChart(), 1, 0);

        Scene scene = new Scene(grid, 1200, 650);
        stage.setResizable(true);
        stage.setTitle("Aero Engine DT - Ground Control Station");
        stage.setScene(scene);
        stage.show();

        new Thread(() -> {
            try {
                TelemetryResult result = client.fetchTelemetry(runId, "egt_c,cht_c", 0, 200, 100);
                egtPanel.updateData(result);
                chtPanel.updateData(result);
            } catch (Exception e) {
                e.printStackTrace();
            }
        }).start();
    }

    public static void main(String[] args) {
        launch(args);
    }
}