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

package org.apache.dubbo.errorcode.linktest.impl;

import org.apache.dubbo.errorcode.linktest.LinkTester;
import org.apache.dubbo.errorcode.util.ErrorUrlUtils;

import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.CloseableHttpResponse;
import org.apache.http.client.methods.HttpGet;
import org.apache.http.impl.client.CloseableHttpClient;
import org.apache.http.impl.client.HttpClients;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Link tester which requests corresponding document link.
 */
public class HttpRequestingLinkTester implements LinkTester {

    private final CloseableHttpClient httpClient;

    private static final RequestConfig DEFAULT_REQUEST_CONFIG = RequestConfig.custom()
            .setConnectionRequestTimeout(10 * 1000)
            .setSocketTimeout(10 * 1000)
            .setConnectTimeout(10 * 1000)
            .build();

    public HttpRequestingLinkTester() {
        this(HttpClients.custom()
                .setDefaultRequestConfig(DEFAULT_REQUEST_CONFIG).build());
    }

    public HttpRequestingLinkTester(CloseableHttpClient httpClient) {
        this.httpClient = httpClient;
    }

    @Override
    public List<String> test(List<String> codes) {

        if (codes == null || codes.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> sortedCodes = codes.stream()
                .distinct()
                .sorted()
                .collect(Collectors.toList());

        List<String> result = new ArrayList<>();

        for (String code : sortedCodes) {

            String url = ErrorUrlUtils.getErrorUrl(code);

            HttpGet getRequest = new HttpGet(url);
            getRequest.addHeader("Accept-Language", "zh-CN");

            try (CloseableHttpResponse resp = httpClient.execute(getRequest)) {
                if (resp.getStatusLine().getStatusCode() != 200) {
                    result.add(code);
                }

            } catch (IOException e) {
                System.out.println("Unable to get request this url: " + url + "(code: " + code + ") Stack trace is below: ");
                e.printStackTrace();

                // Treat it as if the document didn't exist.
                result.add(code);
            }
        }

        return result;
    }

    @Override
    public void close() {
        try {
            httpClient.close();
        } catch (IOException e) {
            System.out.println("Error occurred when closing http client. Stack trace is below: ");
            e.printStackTrace();
        }
    }
}
