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
import java.net.http.HttpTimeoutException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class RunsClient {

    private final String baseUrl;
    private final HttpClient client = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .connectTimeout(Duration.ofSeconds(5))
            .build();

    public RunsClient(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    /**
     * @throws ConnectException            if the server refuses the connection
     *                                     (down / wrong port)
     * @throws HttpConnectTimeoutException if the server doesn't respond in time
     * @throws UnknownHostException        if baseUrl's host can't be resolved
     * @throws RuntimeException            if the server responds with a non-200
     *                                     status
     * @throws JSONException               if the response body isn't valid/expected
     *                                     JSON
     */
    public List<RunInfo> fetchRuns() throws Exception {
        String url = baseUrl + "/runs/";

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

        JSONArray array;
        try {
            array = new JSONArray(response.body());
        } catch (JSONException e) {
            throw new JSONException("Expected a JSON array from " + url + " but got: " + truncate(response.body()));
        }

        List<RunInfo> runs = new ArrayList<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj;
            try {
                obj = array.getJSONObject(i);
            } catch (JSONException e) {
                throw new JSONException("Run entry at index " + i + " was not a JSON object.");
            }

            try {
                runs.add(new RunInfo(
                        obj.getString("run_id"),
                        obj.getString("session_name"),
                        obj.getInt("row_count"),
                        obj.getDouble("t_start"),
                        obj.getDouble("t_end")));
            } catch (JSONException e) {
                throw new JSONException("Run entry at index " + i + " is missing an expected field: " + obj);
            }
        }
        return runs;
    }

    private String truncate(String s) {
        if (s == null)
            return "(empty)";
        return s.length() > 200 ? s.substring(0, 200) + "..." : s;
    }
}