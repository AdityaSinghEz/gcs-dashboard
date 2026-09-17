package com.aerodt.gcs;

public record RunInfo(String runId, String sessionName, int rowCount, double tStart, double tEnd) {
    @Override
    public String toString() {
        return sessionName;
    }
}