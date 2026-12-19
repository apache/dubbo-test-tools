/*
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements.  See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License.  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.apache.dubbo.errorcode.linktest;

import org.apache.dubbo.errorcode.util.ErrorUrlUtils;

import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveTask;
import java.util.stream.Collectors;

/**
 * Link testing (fork-join) task.
 */
public class LinkTestingForkJoinTask extends RecursiveTask<Map<String, Boolean>> {

    static final int DEFAULT_CONNECT_TIMEOUT_MS = 10_000;

    static final int DEFAULT_CONNECTION_REQUEST_TIMEOUT_MS = 10_000;

    static final int DEFAULT_SOCKET_TIMEOUT_MS = 30_000;

    private static final CloseableHttpClient HTTP_CLIENT = createHttpClient(
        DEFAULT_CONNECT_TIMEOUT_MS,
        DEFAULT_CONNECTION_REQUEST_TIMEOUT_MS,
        DEFAULT_SOCKET_TIMEOUT_MS
    );

    private static final int THRESHOLD = 10;

    private final int start;

    private final int end;

    private final List<String> url;

    private final CloseableHttpClient httpClient;

    private static final ForkJoinPool FORK_JOIN_POOL = new ForkJoinPool();

    public LinkTestingForkJoinTask(int start, int end, List<String> url) {
        this(start, end, url, HTTP_CLIENT);
    }

    LinkTestingForkJoinTask(int start, int end, List<String> url, CloseableHttpClient httpClient) {
        this.start = start;
        this.end = end;
        this.url = url;
        this.httpClient = httpClient;
    }

    static RequestConfig buildRequestConfig(int connectTimeoutMs, int connectionRequestTimeoutMs, int socketTimeoutMs) {
        return RequestConfig.custom()
            .setConnectTimeout(connectTimeoutMs)
            .setConnectionRequestTimeout(connectionRequestTimeoutMs)
            .setSocketTimeout(socketTimeoutMs)
            .build();
    }

    static CloseableHttpClient createHttpClient(int connectTimeoutMs, int connectionRequestTimeoutMs, int socketTimeoutMs) {
        return HttpClients.custom()
            .setDefaultRequestConfig(buildRequestConfig(connectTimeoutMs, connectionRequestTimeoutMs, socketTimeoutMs))
            .build();
    }

    @Override
    protected Map<String, Boolean> compute() {

        if (end - start >= THRESHOLD) {

            int middle = (start + end) / 2;

            LinkTestingForkJoinTask left = new LinkTestingForkJoinTask(start, middle, url, httpClient);
            LinkTestingForkJoinTask right = new LinkTestingForkJoinTask(middle, end, url, httpClient);

            left.fork();
            right.fork();

            Map<String, Boolean> leftR = left.join();
            Map<String, Boolean> rightR = right.join();

            Map<String, Boolean> result = new HashMap<>(end - start);

            result.putAll(leftR);
            result.putAll(rightR);

            return result;

        } else {

            HashMap<String, Boolean> result = new HashMap<>();

            for (int i = start; i < end; i++) {

                String targetUrl = url.get(i);
                HttpGet getRequest = new HttpGet(targetUrl);
                getRequest.addHeader("Accept-Language", "zh-CN");

                try (CloseableHttpResponse resp = httpClient.execute(getRequest)) {
                    result.put(targetUrl, resp.getStatusLine().getStatusCode() == 200);
                } catch (IOException e) {
                    System.err.println("Warning: failed to reach " + targetUrl + ": " + e.getMessage());
                    result.put(targetUrl, false);
                }
            }

            return result;
        }
    }

    public static void closeHttpClient() {
        try {
            HTTP_CLIENT.close();
            FORK_JOIN_POOL.shutdown();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }

    public static List<String> findDocumentMissingErrorCodes(List<String> codes) {

        List<String> urls = codes.stream().distinct().sorted().map(ErrorUrlUtils::getErrorUrl).collect(Collectors.toList());
        LinkTestingForkJoinTask firstTask = new LinkTestingForkJoinTask(0, urls.size(), urls);

        Set<Map.Entry<String, Boolean>> linkResults = FORK_JOIN_POOL.invoke(firstTask).entrySet();

        return linkResults.stream()
            .filter(e -> !e.getValue())
            .map(Map.Entry::getKey)
            .map(ErrorUrlUtils::getErrorCodeThroughErrorUrl)
            .collect(Collectors.toList());
    }
}
