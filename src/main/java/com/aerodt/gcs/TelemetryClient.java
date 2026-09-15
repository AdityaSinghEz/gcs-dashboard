package com.aerodt.gcs;

import org.json.JSONArray;
import org.json.JSONObject;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TelemetryClient {

    private final String baseUrl;
    private final HttpClient client = HttpClient.newHttpClient();

    public TelemetryClient(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public TelemetryResult fetchTelemetry(String runId, String channels, double start, double end, int targetBuckets)
            throws Exception {

        String url = baseUrl + "/runs/" + runId + "/telemetry"
                + "?start=" + start
                + "&end=" + end
                + "&target_buckets=" + targetBuckets;

        if (channels != null && !channels.isEmpty()) {
            url += "&channels=" + channels;
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .GET()
                .build();

        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() != 200) {
            throw new RuntimeException("Server returned status " + response.statusCode() + ": " + response.body());
        }

        JSONObject json = new JSONObject(response.body());
        JSONObject metadata = json.getJSONObject("metadata");
        JSONObject data = json.getJSONObject("data");
        JSONObject channelsJSON = data.getJSONObject("channels");
        JSONObject timeRangeServed = metadata.getJSONObject("time_range_served");
        double actualStart = timeRangeServed.getDouble("start");
        double step = timeRangeServed.getDouble("step");
        int pointCount;
        JSONObject resolution = metadata.optJSONObject("resolution");
        if (resolution != null && resolution.has("point_count")) {
            pointCount = resolution.getInt("point_count");
        } else {
            String firstKey = channelsJSON.keySet().iterator().next();
            pointCount = channelsJSON.getJSONArray(firstKey).length();
        }

        List<Double> timeList = new ArrayList<>();
        for (int i = 0; i < pointCount; i++) {
            timeList.add(actualStart + i * step);
        }

        Map<String, List<Double>> channelMap = new HashMap<>();
        for (String key : channelsJSON.keySet()) {
            channelMap.put(key, jsonArrayToList(channelsJSON.getJSONArray(key)));
        }

        return new TelemetryResult(timeList, channelMap);
    }

    private List<Double> jsonArrayToList(JSONArray array) {
        List<Double> list = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            list.add(array.getDouble(i));
        }
        return list;
    }
}