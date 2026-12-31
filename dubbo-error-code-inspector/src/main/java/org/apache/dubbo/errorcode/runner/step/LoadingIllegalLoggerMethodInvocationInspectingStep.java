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

import org.apache.dubbo.errorcode.extractor.InvalidLoggerInvocationLocator;
import org.apache.dubbo.errorcode.extractor.JdtBasedInvalidLoggerInvocationLocator;
import org.apache.dubbo.errorcode.model.LoggerMethodInvocation;
import org.apache.dubbo.errorcode.model.MethodDefinition;
import org.apache.dubbo.errorcode.runner.InspectingStep;
import org.apache.dubbo.errorcode.runner.InspectingStepChain;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Step 2 - Find the line numbers where non-designated loggers are invoked.
 */
public class LoadingIllegalLoggerMethodInvocationInspectingStep implements InspectingStep {

    private static final InvalidLoggerInvocationLocator INVALID_LOGGER_INVOCATION_LOCATOR = new JdtBasedInvalidLoggerInvocationLocator();

    @Override
    public void run(Map<String, Object> data, InspectingStepChain chain) {
        System.out.println("Locating illegal logger method invocations...");
        long millis1 = System.currentTimeMillis();

        Map<String, List<MethodDefinition>> illegalLoggerMethodInvocations = (Map<String, List<MethodDefinition>>) data.get("illegalLoggerMethodInvocations");

        Map<String, List<MethodDefinition>> illegalInvocationClassesAndLoggerMethods = illegalLoggerMethodInvocations.entrySet()
                .stream()
                .filter(e -> !e.getValue().isEmpty())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));

        Map<String, List<LoggerMethodInvocation>> invalidLoggerMethodInvocationLocations = new HashMap<>();

        Set<String> illegalInvocationClasses = illegalInvocationClassesAndLoggerMethods.keySet();
        illegalInvocationClasses.forEach(x ->
                invalidLoggerMethodInvocationLocations.put(
                        x, INVALID_LOGGER_INVOCATION_LOCATOR.locateInvalidLoggerInvocation(x)
                )
        );

        long millis2 = System.currentTimeMillis();
        System.out.println("Milliseconds elapsed: " + (millis2 - millis1));

        data.put("illegalInvocationClassesAndLoggerMethods", illegalInvocationClassesAndLoggerMethods);
        data.put("illegalLoggerMethodInvocations", illegalLoggerMethodInvocations);
        data.put("invalidLoggerMethodInvocationLocations", invalidLoggerMethodInvocationLocations);

        chain.run(data);
    }
}
