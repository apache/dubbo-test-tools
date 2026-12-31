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

import org.apache.dubbo.errorcode.config.ErrorCodeInspectorConfig;
import org.apache.dubbo.errorcode.linktest.LinkTestingForkJoinTask;
import org.apache.dubbo.errorcode.reporter.InspectionResult;
import org.apache.dubbo.errorcode.runner.InspectingStepChain;
import org.apache.dubbo.errorcode.runner.InspectingStepChainImpl;
import org.apache.dubbo.errorcode.util.CollectionUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * Error code extractor main class.
 */
public class Main {

    public static void main(String[] args) {

        String directoryToInspect = args[0];
        System.out.println("Directory to inspect: " + directoryToInspect);

        Map<String, Object> data = new HashMap<>(CollectionUtil.mapOf("directoryToInspect", directoryToInspect));
        InspectingStepChain inspectingStepChain = new InspectingStepChainImpl();
        inspectingStepChain.run(data);

        InspectionResult inspectionResult = (InspectionResult) data.get("inspectionResult");

        cleanUp();

        if (ErrorCodeInspectorConfig.REPORT_AS_ERROR) {
            if (!inspectionResult.getIllegalInvocations().isEmpty() ||
                    !inspectionResult.getLinkNotReachableErrorCodes().isEmpty()) {

                throw new IllegalStateException("Invalid situation occurred, check console or log for details;");
            }
        } else {
            System.out.println("Tolerance mode enabled, will not throw exception.");
        }
    }

    private static void cleanUp() {
        LinkTestingForkJoinTask.closeHttpClient();
    }
}
