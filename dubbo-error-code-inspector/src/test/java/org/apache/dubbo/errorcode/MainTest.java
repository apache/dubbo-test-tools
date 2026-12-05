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

package org.apache.dubbo.errorcode;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Tests for executor lifecycle management in {@link Main}.
 */
class MainTest {

    @Test
    void testCreateExecutorUsesDaemonThreadsAndAllowsCoreTimeout() throws Exception {
        ThreadPoolExecutor executor = Main.createExecutor();
        try {
            Assertions.assertTrue(executor.allowsCoreThreadTimeOut());

            AtomicReference<Thread> workerThread = new AtomicReference<>();
            CountDownLatch done = new CountDownLatch(1);
            executor.submit(() -> {
                workerThread.set(Thread.currentThread());
                done.countDown();
            });

            Assertions.assertTrue(done.await(5, TimeUnit.SECONDS));
            Assertions.assertNotNull(workerThread.get());
            Assertions.assertTrue(workerThread.get().isDaemon());
            Assertions.assertTrue(workerThread.get().getName().startsWith("dubbo-eci-worker-"));
        } finally {
            Main.cleanUp(executor, null);
        }
    }

    @Test
    void testRunShutsDownExecutorAndRunsCleanupOnUncaughtException() throws Exception {
        ThreadPoolExecutor executor = Main.createExecutor();
        // Start a worker thread so the pool has active threads before run() fails.
        CountDownLatch workerStarted = new CountDownLatch(1);
        executor.submit(workerStarted::countDown);
        Assertions.assertTrue(workerStarted.await(5, TimeUnit.SECONDS));

        AtomicBoolean postCleanUpCalled = new AtomicBoolean(false);
        Assertions.assertThrows(
            RuntimeException.class,
            () -> Main.run(new String[] {"/non-existent-dubbo-eci-path"}, executor, () -> postCleanUpCalled.set(true))
        );

        Assertions.assertTrue(executor.isShutdown());
        Assertions.assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));
        Assertions.assertTrue(postCleanUpCalled.get());
    }
}
