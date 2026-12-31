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

package org.apache.dubbo.errorcode.runner;

import org.apache.dubbo.errorcode.runner.step.ErrorCodeScanningRunnerStep;
import org.apache.dubbo.errorcode.runner.step.LinkTestingRunnerStep;
import org.apache.dubbo.errorcode.runner.step.LoadingIllegalLoggerMethodInvocationRunnerStep;
import org.apache.dubbo.errorcode.runner.step.ReportingRunnerStep;

import java.lang.reflect.InvocationTargetException;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

/**
 * Info here.
 */
public class RunnerStepChainImpl implements RunnerStepChain {

    private final List<Class<? extends RunnerStep>> steps = Arrays.asList(
            ErrorCodeScanningRunnerStep.class,
            LoadingIllegalLoggerMethodInvocationRunnerStep.class,
            LinkTestingRunnerStep.class,
            ReportingRunnerStep.class);

    private int index = 0;

    @Override
    public void run(Map<String, Object> data) {
        if (index < steps.size()) {
            RunnerStep step;

            try {
                step = steps.get(index).getConstructor().newInstance();
            } catch (InstantiationException | NoSuchMethodException | InvocationTargetException |
                     IllegalAccessException e) {
                throw new RuntimeException(e);
            }

            index++;
            step.run(data, this);
        }
    }
}
