package com.aerodt.gcs;

import com.opencsv.CSVReader;
import java.io.FileReader;
import java.util.function.Consumer;

public class CsvReplay {
    private final String path; // to store file location we read from
    private final Consumer<SensorSample> onSample; // calls function for each row and returns nothing

    public CsvReplay(String path, Consumer<SensorSample> onSample) {
        this.path = path;
        this.onSample = onSample;
    }

    public void playback() throws Exception {
        try (CSVReader reader = new CSVReader(new FileReader(path))) {
            String[] row;
            boolean first = true;
            while ((row = reader.readNext()) != null) {
                if (first) {
                    first = false;
                    continue;
                }
                double time = Double.parseDouble(row[0]);
                double egt = Double.parseDouble(row[1]);
                SensorSample sample = new SensorSample(time, egt);
                onSample.accept(sample);
            }
        }
    }
}