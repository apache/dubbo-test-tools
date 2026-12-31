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
import org.apache.dubbo.errorcode.model.LoggerMethodInvocation;
import org.apache.dubbo.errorcode.model.MethodDefinition;
import org.apache.dubbo.errorcode.reporter.InspectionResult;
import org.apache.dubbo.errorcode.runner.InspectingStep;
import org.apache.dubbo.errorcode.runner.InspectingStepChain;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Step 4 - Make a brief report.
 */
public class ReportingInspectingStep implements InspectingStep {
    @Override
    public void run(Map<String, Object> data, InspectingStepChain chain) {

        List<String> codes = (List<String>) data.get("codes");
        Map<String, List<MethodDefinition>> illegalInvocationClassesAndLoggerMethods = (Map<String, List<MethodDefinition>>) data.get("illegalInvocationClassesAndLoggerMethods");
        Map<String, List<LoggerMethodInvocation>> invalidLoggerMethodInvocationLocations = (Map<String, List<LoggerMethodInvocation>>) data.get("invalidLoggerMethodInvocationLocations");
        List<String> linksNotReachable = (List<String>) data.get("linksNotReachable");

        InspectionResult inspectionResult = getInspectionResult(
                codes,
                illegalInvocationClassesAndLoggerMethods,
                invalidLoggerMethodInvocationLocations,
                linksNotReachable);

        ErrorCodeInspectorConfig.REPORTERS.forEach(x -> x.report(inspectionResult));

        chain.run(data);
    }

    private static InspectionResult getInspectionResult(List<String> codes,
                                                        Map<String, List<MethodDefinition>> illegalInvocationClassesAndLoggerMethods,
                                                        Map<String, List<LoggerMethodInvocation>> invalidLoggerMethodInvocationLocations,
                                                        List<String> linksNotReachable) {
        InspectionResult inspectionResult = new InspectionResult();

        inspectionResult.setAllErrorCodes(
                codes.stream()
                        .distinct()
                        .sorted().collect(Collectors.toList()));

        inspectionResult.setLinkNotReachableErrorCodes(linksNotReachable);
        inspectionResult.setIllegalInvocations(illegalInvocationClassesAndLoggerMethods);
        inspectionResult.setInvalidLoggerMethodInvocationLocations(invalidLoggerMethodInvocationLocations);

        return inspectionResult;
    }
}
