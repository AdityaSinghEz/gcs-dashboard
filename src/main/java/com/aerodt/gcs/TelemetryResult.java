package com.aerodt.gcs;

import java.util.List;
import java.util.Map;

public record TelemetryResult(List<Double> time, Map<String, List<Double>> channels) {
    
}
