package com.aerodt.gcs;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.net.ConnectException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class TelemetryClient {

    private final String baseUrl;
    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public TelemetryClient(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /**
     * @throws ConnectException if the server refuses the connection
     * @throws HttpConnectTimeoutException if the server doesn't respond in time
     * @throws UnknownHostException if baseUrl's host can't be resolved
     * @throws RuntimeException if the server responds with a non-200 status
     * @throws JSONException if the response body isn't valid/expected JSON
     */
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

        HttpResponse<String> response;
        try {
            response = client.send(request, HttpResponse.BodyHandlers.ofString());
        } catch (HttpConnectTimeoutException e) {
            throw new HttpConnectTimeoutException("Timed out connecting to " + baseUrl);
        } catch (ConnectException e) {
            throw new ConnectException("Could not connect to " + baseUrl + " - is the server running?");
        } catch (UnknownHostException e) {
            throw new UnknownHostException("Could not resolve host in URL: " + baseUrl);
        }

        if (response.statusCode() != 200) {
            throw new RuntimeException(
                    "GET " + url + " returned status " + response.statusCode() + ": " + truncate(response.body()));
        }

        JSONObject json;
        try {
            json = new JSONObject(response.body());
        } catch (JSONException e) {
            throw new JSONException("Expected JSON object from " + url + " but got: " + truncate(response.body()));
        }

        JSONObject metadata;
        JSONObject data;
        JSONObject channelsJSON;
        try {
            metadata = json.getJSONObject("metadata");
            data = json.getJSONObject("data");
            channelsJSON = data.getJSONObject("channels");
        } catch (JSONException e) {
            throw new JSONException("Response is missing metadata/data/channels. Full body: " + truncate(json.toString()));
        }

        double actualStart;
        double step;
        try {
            JSONObject timeRangeServed = metadata.getJSONObject("time_range_served");
            actualStart = timeRangeServed.getDouble("start");
            step = timeRangeServed.getDouble("step");
        } catch (JSONException e) {
            throw new JSONException("Response metadata is missing time_range_served.start/step: " + metadata);
        }

        int pointCount;
        JSONObject resolution = metadata.optJSONObject("resolution");
        if (resolution != null && resolution.has("point_count")) {
            pointCount = resolution.getInt("point_count");
        } else if (!channelsJSON.keySet().isEmpty()) {
            String firstKey = channelsJSON.keySet().iterator().next();
            pointCount = channelsJSON.getJSONArray(firstKey).length();
        } else {
            pointCount = 0;
        }

        List<Double> timeList = new ArrayList<>();
        for (int i = 0; i < pointCount; i++) {
            timeList.add(actualStart + i * step);
        }

        Map<String, List<Double>> channelMap = new HashMap<>();
        for (String key : channelsJSON.keySet()) {
            try {
                channelMap.put(key, jsonArrayToList(channelsJSON.getJSONArray(key)));
            } catch (JSONException e) {
                throw new JSONException("Channel '" + key + "' did not contain a valid number array.");
            }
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

    private String truncate(String s) {
        if (s == null) return "(empty)";
        return s.length() > 200 ? s.substring(0, 200) + "..." : s;
    }
}