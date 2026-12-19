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

import org.apache.http.client.config.RequestConfig;
import org.apache.http.impl.client.CloseableHttpClient;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.time.Duration;
import java.util.Arrays;
import java.util.Collections;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Tests of LinkTestingForkJoinTask.
 */
class LinkTestingForkJoinTaskTest {
    @Test
    void test() {
        Assertions.assertEquals(
            Collections.singletonList("9999-1"), LinkTestingForkJoinTask.findDocumentMissingErrorCodes(
                Arrays.asList("9999-1", "1-1")
            )
        );
    }

    @Test
    void testDefaultRequestConfigHasBoundedTimeouts() {
        RequestConfig config = LinkTestingForkJoinTask.buildRequestConfig(
            LinkTestingForkJoinTask.DEFAULT_CONNECT_TIMEOUT_MS,
            LinkTestingForkJoinTask.DEFAULT_CONNECTION_REQUEST_TIMEOUT_MS,
            LinkTestingForkJoinTask.DEFAULT_SOCKET_TIMEOUT_MS
        );

        Assertions.assertEquals(10_000, config.getConnectTimeout());
        Assertions.assertEquals(10_000, config.getConnectionRequestTimeout());
        Assertions.assertEquals(30_000, config.getSocketTimeout());
    }

    @Test
    void testStalledConnectionTimesOutAndReportsUnreachable() throws IOException {
        CountDownLatch releaseServer = new CountDownLatch(1);
        AtomicReference<Socket> acceptedSocket = new AtomicReference<>();

        try (ServerSocket serverSocket = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
             CloseableHttpClient shortTimeoutClient = LinkTestingForkJoinTask.createHttpClient(500, 500, 300)) {

            Thread stallingServer = new Thread(() -> {
                try {
                    Socket socket = serverSocket.accept();
                    acceptedSocket.set(socket);
                    releaseServer.await();
                } catch (Exception ignored) {
                    // Server closed during test cleanup.
                }
            }, "stalling-http-server");
            stallingServer.setDaemon(true);
            stallingServer.start();

            String stalledUrl = "http://127.0.0.1:" + serverSocket.getLocalPort() + "/faq/1/1";
            LinkTestingForkJoinTask task = new LinkTestingForkJoinTask(
                0, 1, Collections.singletonList(stalledUrl), shortTimeoutClient
            );

            Map<String, Boolean> result = Assertions.assertTimeoutPreemptively(
                Duration.ofSeconds(5),
                task::compute
            );

            Assertions.assertEquals(Boolean.FALSE, result.get(stalledUrl));
        } finally {
            releaseServer.countDown();
            Socket socket = acceptedSocket.get();
            if (socket != null) {
                try {
                    socket.close();
                } catch (IOException ignored) {
                }
            }
        }
    }
}
