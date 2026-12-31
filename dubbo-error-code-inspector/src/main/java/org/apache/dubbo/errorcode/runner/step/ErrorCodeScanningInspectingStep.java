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

package org.apache.dubbo.errorcode.runner.step;

import org.apache.dubbo.errorcode.config.ErrorCodeInspectorConfig;
import org.apache.dubbo.errorcode.extractor.ErrorCodeExtractor;
import org.apache.dubbo.errorcode.extractor.JavassistConstantPoolErrorCodeExtractor;
import org.apache.dubbo.errorcode.model.MethodDefinition;
import org.apache.dubbo.errorcode.runner.InspectingStep;
import org.apache.dubbo.errorcode.runner.InspectingStepChain;
import org.apache.dubbo.errorcode.util.FileUtils;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Step 1 - Scan error codes and logger invocation.
 */
public class ErrorCodeScanningInspectingStep implements InspectingStep {
    private final ThreadPoolExecutor executor = new ThreadPoolExecutor(16, 32, 2, TimeUnit.MINUTES, new LinkedBlockingQueue<>());

    private final ErrorCodeExtractor errorCodeExtractor = new JavassistConstantPoolErrorCodeExtractor();

    @Override
    public void run(Map<String, Object> data, InspectingStepChain chain) {
        System.out.println("Scanning error codes and detecting invalid logger invocation...");

        long millis1 = System.currentTimeMillis();

        try {
            List<Path> targetFolders = FileUtils.getAllClassFilePaths((String) data.get("directoryToInspect"));
            Map<Path, List<String>> fileBasedCodes = new HashMap<>(1024);
            List<String> codes = Collections.synchronizedList(new ArrayList<>(30));
            Map<String, List<MethodDefinition>> illegalLoggerMethodInvocations = new ConcurrentHashMap<>(256);

            CountDownLatch countDownLatch = new CountDownLatch(targetFolders.size());

            for (Path folder : targetFolders) {
                executor.submit(() -> handleSinglePackageFolder(
                        fileBasedCodes,
                        codes,
                        illegalLoggerMethodInvocations,
                        countDownLatch,
                        folder, (String) data.get("directoryToInspect")));
            }

            try {
                countDownLatch.await();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }

            data.put("fileBasedCodes", fileBasedCodes);
            data.put("codes", codes);
            data.put("illegalLoggerMethodInvocations", illegalLoggerMethodInvocations);
        } finally {
            executor.shutdown();
        }

        long millis2 = System.currentTimeMillis();
        System.out.println("Milliseconds elapsed: " + (millis2 - millis1));

        chain.run(data);
    }

    private void handleSinglePackageFolder(Map<Path, List<String>> fileBasedCodes,
                                                  List<String> codes,
                                                  Map<String, List<MethodDefinition>> illegalLoggerMethodInvocation,
                                                  CountDownLatch countDownLatch,
                                                  Path folder, String directoryToInspect) {

        try (Stream<Path> classFilesStream = Files.walk(folder)) {

            List<Path> classFiles = classFilesStream
                    .filter(x -> x.toFile().isFile())
                    .filter(x -> !ErrorCodeInspectorConfig.EXCLUSIONS.contains(Paths.get(directoryToInspect).relativize(x).toString()))
                    .collect(Collectors.toList());

            classFiles.forEach(x -> {

                List<String> fileBasedCodesErrorCodeList = new ArrayList<>(4);
                List<String> extractedCodeList = errorCodeExtractor.getErrorCodes(x.toString());
                illegalLoggerMethodInvocation.put(x.toString(), errorCodeExtractor.getIllegalLoggerMethodInvocations(x.toString()));

                if (!extractedCodeList.isEmpty()) {
                    fileBasedCodesErrorCodeList.addAll(extractedCodeList.stream().distinct().collect(Collectors.toList()));
                    fileBasedCodes.put(x, fileBasedCodesErrorCodeList);

                    codes.addAll(extractedCodeList);
                }
            });

        } catch (IOException ignored) {
            // ignored.
        } finally {
            countDownLatch.countDown();
        }
    }
}
