package com.aerodt.gcs;

import javafx.application.Application;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.chart.LineChart;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.scene.control.ScrollPane;
import javafx.stage.Stage;
import java.util.List;

public class GcsApplication extends Application {

    private final String apiUrl = AppConfig.apiUrl();
    private final TelemetryClient telemetryClient = new TelemetryClient(apiUrl);
    private final RunsClient runsClient = new RunsClient(apiUrl);

    private final TelemetryChartPanel egtPanel = new TelemetryChartPanel("Engine EGT", "EGT (C)", "egt_c");
    private final TelemetryChartPanel chtPanel = new TelemetryChartPanel("Engine CHT", "CHT (C)", "cht_c");
    private final TelemetryChartPanel oilTempPanel = new TelemetryChartPanel("Oil Temp", "Oil Temp (C)", "oil_c");
    private final TelemetryChartPanel oilPressPanel = new TelemetryChartPanel("Oil Pressure", "Oil Pressure (kPa)",
            "oil_press_kpa");
    private final TelemetryChartPanel batteryPanel = new TelemetryChartPanel("Battery", "Bus Voltage (V)", "bus_v");
    private final TelemetryChartPanel rpmPanel = new TelemetryChartPanel("RPM", "RPM", "rpm");
    private final TelemetryChartPanel mapPanel = new TelemetryChartPanel("MAP", "MAP (kPa)", "map_kpa");

    private final MultiSeriesTelemetryChartPanel chtPerCylPanel = new MultiSeriesTelemetryChartPanel(
            "CHT per Cylinder", "CHT (C)",
            new String[] { "cht_c_1", "cht_c_2", "cht_c_3", "cht_c_4" },
            new String[] { "Cyl 1", "Cyl 2", "Cyl 3", "Cyl 4" });

    private final MultiSeriesTelemetryChartPanel egtPerCylPanel = new MultiSeriesTelemetryChartPanel(
            "EGT per Cylinder", "EGT (C)",
            new String[] { "egt_c_1", "egt_c_2", "egt_c_3", "egt_c_4" },
            new String[] { "Cyl 1", "Cyl 2", "Cyl 3", "Cyl 4" });

    private final MultiSeriesTelemetryChartPanel lambdaPanel = new MultiSeriesTelemetryChartPanel(
            "Lambda per Cylinder", "Lambda",
            new String[] { "lambda_1", "lambda_2", "lambda_3", "lambda_4" },
            new String[] { "Cyl 1", "Cyl 2", "Cyl 3", "Cyl 4" });

    private static final String ALL_CHANNELS = String.join(",",
            "egt_c", "cht_c", "oil_c", "oil_press_kpa", "bus_v", "rpm", "map_kpa",
            "cht_c_1", "cht_c_2", "cht_c_3", "cht_c_4",
            "egt_c_1", "egt_c_2", "egt_c_3", "egt_c_4",
            "lambda_1", "lambda_2", "lambda_3", "lambda_4");

    private Label statusLabel;
    private Label errorLabel;

    @Override
    public void start(Stage stage) {
        ComboBox<RunInfo> runSelector = new ComboBox<>();
        runSelector.setPromptText("Select a run...");
        runSelector.setPrefWidth(320);

        statusLabel = new Label("Loading runs...");
        errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: red; -fx-font-weight: bold;");
        errorLabel.setWrapText(true);

        HBox topBar = new HBox(10, new Label("Run:"), runSelector, statusLabel);
        topBar.setPadding(new Insets(10));
        VBox topArea = new VBox(topBar, errorLabel);

        GridPane grid = new GridPane();
        grid.setHgap(10);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));

        LineChart<Number, Number> rpmChart = rpmPanel.getChart();
        LineChart<Number, Number> mapChart = mapPanel.getChart();
        LineChart<Number, Number> oilPressChart = oilPressPanel.getChart();
        LineChart<Number, Number> oilTempChart = oilTempPanel.getChart();
        LineChart<Number, Number> egtCylChart = egtPerCylPanel.getChart();
        LineChart<Number, Number> chtCylChart = chtPerCylPanel.getChart();
        LineChart<Number, Number> lambdaCylChart = lambdaPanel.getChart();
        LineChart<Number, Number> busVChart = batteryPanel.getChart();
        LineChart<Number, Number> egtAggChart = egtPanel.getChart();
        LineChart<Number, Number> chtAggChart = chtPanel.getChart();

        rpmChart.setPrefSize(320, 260);
        mapChart.setPrefSize(320, 260);
        oilPressChart.setPrefSize(320, 260);
        oilTempChart.setPrefSize(320, 260);
        egtCylChart.setPrefSize(640, 240);
        chtCylChart.setPrefSize(640, 240);
        lambdaCylChart.setPrefSize(640, 240);
        busVChart.setPrefSize(160, 140);
        egtAggChart.setPrefSize(160, 140);
        chtAggChart.setPrefSize(160, 140);

        grid.add(rpmChart,       0, 0, 2, 2);
        grid.add(mapChart,       2, 0, 2, 2);
        grid.add(oilPressChart,  4, 0, 2, 2);
        grid.add(oilTempChart,   6, 0, 2, 2);

        grid.add(egtCylChart,    0, 2, 4, 2);
        grid.add(chtCylChart,    4, 2, 4, 2);
        grid.add(lambdaCylChart, 0, 4, 4, 2);

        grid.add(busVChart,      4, 4, 2, 1);
        grid.add(egtAggChart,    6, 4, 2, 1);
        grid.add(chtAggChart,    4, 5, 2, 1);

        egtPanel.setOnError(this::showError);
        chtPanel.setOnError(this::showError);
        oilTempPanel.setOnError(this::showError);
        oilPressPanel.setOnError(this::showError);
        batteryPanel.setOnError(this::showError);
        rpmPanel.setOnError(this::showError);
        mapPanel.setOnError(this::showError);
        chtPerCylPanel.setOnError(this::showError);
        egtPerCylPanel.setOnError(this::showError);
        lambdaPanel.setOnError(this::showError);

        ScrollPane scrollPane = new ScrollPane(grid);
        scrollPane.setFitToWidth(true);

        BorderPane root = new BorderPane();
        root.setTop(topArea);
        root.setCenter(scrollPane);

        Scene scene = new Scene(root, 1200, 800);
        stage.setResizable(true);
        stage.setTitle("Aero Engine DT - Ground Control Station");
        stage.setScene(scene);
        stage.setMaximized(true);
        stage.show();

        runSelector.setOnAction(e -> {
            try {
                RunInfo selected = runSelector.getValue();
                if (selected != null) {
                    clearError();
                    statusLabel.setText("Loading " + selected.sessionName() + "...");
                    loadTelemetryForRun(selected);
                }
            } catch (Exception ex) {
                showError("Unexpected error handling run selection: " + ex.getMessage());
            }
        });

        loadRunList(runSelector);
    }

    private void loadRunList(ComboBox<RunInfo> runSelector) {
        statusLabel.setText("Loading runs...");
        new Thread(() -> {
            try {
                List<RunInfo> runs = runsClient.fetchRuns();

                if (runs.isEmpty()) {
                    Platform.runLater(() -> {
                        statusLabel.setText("No runs available.");
                        showError("The server has no runs to display yet.");
                    });
                    return;
                }

                Platform.runLater(() -> {
                    runSelector.getItems().setAll(runs);
                    statusLabel.setText("Select a run to load telemetry.");
                });
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    statusLabel.setText("Failed to load runs.");
                    showError(describeException(ex));
                });
            }
        }).start();
    }

    private void loadTelemetryForRun(RunInfo run) {
        new Thread(() -> {
            try {
                TelemetryResult result = telemetryClient.fetchTelemetry(
                        run.runId(), ALL_CHANNELS, run.tStart(), run.tEnd(), 100);

                if (result.time().isEmpty()) {
                    Platform.runLater(() -> {
                        statusLabel.setText("No data for " + run.sessionName());
                        showError("This run returned zero data points for the requested range.");
                    });
                    return;
                }

                egtPanel.updateData(result);
                chtPanel.updateData(result);
                oilTempPanel.updateData(result);
                oilPressPanel.updateData(result);
                batteryPanel.updateData(result);
                rpmPanel.updateData(result);
                mapPanel.updateData(result);
                chtPerCylPanel.updateData(result);
                egtPerCylPanel.updateData(result);
                lambdaPanel.updateData(result);

                Platform.runLater(() -> statusLabel.setText("Loaded " + run.sessionName()));
            } catch (Exception ex) {
                Platform.runLater(() -> {
                    statusLabel.setText("Failed to load " + run.sessionName());
                    showError(describeException(ex));
                });
            }
        }).start();
    }

    private String describeException(Exception ex) {
        if (ex instanceof java.net.http.HttpConnectTimeoutException) {
            return "Connection timed out: " + ex.getMessage();
        }
        if (ex instanceof java.net.http.HttpTimeoutException) {
            return "The server took too long to respond.";
        }
        if (ex instanceof java.net.UnknownHostException) {
            return "Server address could not be resolved: " + ex.getMessage();
        }
        if (ex instanceof java.net.ConnectException) {
            return ex.getMessage() != null ? ex.getMessage() : "Cannot reach the server.";
        }
        if (ex instanceof org.json.JSONException) {
            return "Could not understand the server's response: " + ex.getMessage();
        }
        if (ex instanceof IllegalArgumentException) {
            return "Configuration error: " + ex.getMessage();
        }
        return ex.getClass().getSimpleName() + ": " + ex.getMessage();
    }

    private void showError(String message) {
        errorLabel.setText(message);
    }

    private void clearError() {
        errorLabel.setText("");
    }

    public static void main(String[] args) {
        launch(args);
    }
}