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

import org.apache.dubbo.errorcode.linktest.LinkTestingForkJoinTask;
import org.apache.dubbo.errorcode.runner.InspectingStep;
import org.apache.dubbo.errorcode.runner.InspectingStepChain;

import java.util.List;
import java.util.Map;

/**
 * Step 3 - Verify whether documentation exists for the error code.
 */
public class LinkTestingInspectingStep implements InspectingStep {
    @Override
    public void run(Map<String, Object> data, InspectingStepChain chain) {
        System.out.println("Finding error codes that document links are not reachable...");
        long millis1 = System.currentTimeMillis();

        List<String> linksNotReachable;

        try {
            linksNotReachable = LinkTestingForkJoinTask.findDocumentMissingErrorCodes((List<String>) data.get("codes"));
        } finally {
            LinkTestingForkJoinTask.closeHttpClient();
        }

        long millis2 = System.currentTimeMillis();
        System.out.println("Milliseconds elapsed: " + (millis2 - millis1));
        System.out.println();

        data.put("linksNotReachable", linksNotReachable);

        chain.run(data);
    }
}
